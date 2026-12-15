package com.fsb.aistudyassistant.service;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Extrait le texte des fichiers Office modernes (.docx, .pptx, .xlsx) avec le JDK seul :
 * ce sont des archives ZIP contenant du XML. Les anciens formats (.doc, .ppt, .xls) ne sont pas geres.
 */
public final class DocumentTextExtractor {
    private static final long MAX_ENTRY_BYTES = 30L * 1024 * 1024; // protection contre les "zip bombs"
    private static final int MAX_CHARS = 60_000;
    private static final Pattern SLIDE = Pattern.compile("ppt/slides/slide(\\d+)\\.xml");
    private static final Pattern SHEET = Pattern.compile("xl/worksheets/sheet(\\d+)\\.xml");

    private DocumentTextExtractor() { }

    public static String extract(Path file, String extension) throws IOException {
        if ("docx".equals(extension)) return docx(file);
        if ("pptx".equals(extension)) return pptx(file);
        if ("xlsx".equals(extension)) return xlsx(file);
        return "";
    }

    // ---------------- Word ----------------
    private static String docx(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            ZipEntry entry = zip.getEntry("word/document.xml");
            StringBuilder sb = new StringBuilder();
            if (entry != null) readRuns(zip, entry, sb);
            return sb.toString();
        }
    }

    // ---------------- PowerPoint ----------------
    private static String pptx(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            List<ZipEntry> slides = numbered(zip, SLIDE);
            StringBuilder sb = new StringBuilder();
            for (ZipEntry slide : slides) {
                if (sb.length() >= MAX_CHARS) break;
                sb.append("--- Diapositive ").append(number(slide.getName(), SLIDE)).append(" ---\n");
                readRuns(zip, slide, sb);
                sb.append('\n');
            }
            return sb.toString();
        }
    }

    // ---------------- Excel ----------------
    private static String xlsx(Path path) throws IOException {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            List<String> shared = sharedStrings(zip);
            StringBuilder sb = new StringBuilder();
            for (ZipEntry sheet : numbered(zip, SHEET)) {
                if (sb.length() >= MAX_CHARS) break;
                sb.append("--- Feuille ").append(number(sheet.getName(), SHEET)).append(" ---\n");
                readSheet(zip, sheet, shared, sb);
            }
            return sb.toString();
        }
    }

    private static List<String> sharedStrings(ZipFile zip) throws IOException {
        List<String> result = new ArrayList<>();
        ZipEntry entry = zip.getEntry("xl/sharedStrings.xml");
        if (entry == null) return result;
        try (InputStream in = new LimitedInputStream(zip.getInputStream(entry), MAX_ENTRY_BYTES)) {
            XMLStreamReader r = factory().createXMLStreamReader(in);
            StringBuilder current = new StringBuilder();
            while (r.hasNext()) {
                int ev = r.next();
                if (ev == XMLStreamConstants.START_ELEMENT) {
                    String n = r.getLocalName();
                    if ("si".equals(n)) current = new StringBuilder();
                    else if ("t".equals(n)) current.append(r.getElementText());
                } else if (ev == XMLStreamConstants.END_ELEMENT && "si".equals(r.getLocalName())) {
                    result.add(current.toString());
                }
            }
            r.close();
        } catch (XMLStreamException e) {
            throw new IOException("Fichier Excel illisible", e);
        }
        return result;
    }

    private static void readSheet(ZipFile zip, ZipEntry entry, List<String> shared, StringBuilder sb) throws IOException {
        try (InputStream in = new LimitedInputStream(zip.getInputStream(entry), MAX_ENTRY_BYTES)) {
            XMLStreamReader r = factory().createXMLStreamReader(in);
            String cellType = null;
            StringBuilder cell = null;
            while (r.hasNext() && sb.length() < MAX_CHARS) {
                int ev = r.next();
                if (ev == XMLStreamConstants.START_ELEMENT) {
                    String n = r.getLocalName();
                    if ("c".equals(n)) {
                        cellType = r.getAttributeValue(null, "t");
                        cell = new StringBuilder();
                    } else if ("v".equals(n) && cell != null) {
                        String v = r.getElementText();
                        if ("s".equals(cellType)) {
                            try {
                                int idx = Integer.parseInt(v.trim());
                                if (idx >= 0 && idx < shared.size()) cell.append(shared.get(idx));
                            } catch (NumberFormatException ignored) { }
                        } else {
                            cell.append(v);
                        }
                    } else if ("t".equals(n) && cell != null) {
                        cell.append(r.getElementText()); // chaine "inline"
                    }
                } else if (ev == XMLStreamConstants.END_ELEMENT) {
                    String n = r.getLocalName();
                    if ("c".equals(n) && cell != null) {
                        sb.append(cell).append('\t');
                        cell = null;
                    } else if ("row".equals(n)) {
                        sb.append('\n');
                    }
                }
            }
            r.close();
        } catch (XMLStreamException e) {
            throw new IOException("Fichier Excel illisible", e);
        }
    }

    // ---------------- utilitaires ----------------
    /** Lit les elements texte (w:t / a:t), un saut de ligne a chaque fin de paragraphe. */
    private static void readRuns(ZipFile zip, ZipEntry entry, StringBuilder sb) throws IOException {
        try (InputStream in = new LimitedInputStream(zip.getInputStream(entry), MAX_ENTRY_BYTES)) {
            XMLStreamReader r = factory().createXMLStreamReader(in);
            while (r.hasNext() && sb.length() < MAX_CHARS) {
                int ev = r.next();
                if (ev == XMLStreamConstants.START_ELEMENT) {
                    String n = r.getLocalName();
                    if ("t".equals(n)) sb.append(r.getElementText());
                    else if ("tab".equals(n)) sb.append('\t');
                    else if ("br".equals(n)) sb.append('\n');
                } else if (ev == XMLStreamConstants.END_ELEMENT && "p".equals(r.getLocalName())) {
                    sb.append('\n');
                }
            }
            r.close();
        } catch (XMLStreamException e) {
            throw new IOException("Document illisible", e);
        }
    }

    private static List<ZipEntry> numbered(ZipFile zip, Pattern pattern) {
        List<ZipEntry> list = new ArrayList<>();
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (pattern.matcher(e.getName()).matches()) list.add(e);
        }
        list.sort(Comparator.comparingInt(e -> number(e.getName(), pattern)));
        return list;
    }

    private static int number(String name, Pattern pattern) {
        Matcher m = pattern.matcher(name);
        return m.matches() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** XML securise : pas de DTD ni d'entites externes (protection XXE). */
    private static XMLInputFactory factory() {
        XMLInputFactory f = XMLInputFactory.newFactory();
        f.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return f;
    }

    private static final class LimitedInputStream extends FilterInputStream {
        private long remaining;

        LimitedInputStream(InputStream in, long limit) {
            super(in);
            this.remaining = limit;
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0 && --remaining < 0) throw new IOException("Fichier trop volumineux");
            return b;
        }

        @Override
        public int read(byte[] buf, int off, int len) throws IOException {
            int n = super.read(buf, off, len);
            if (n > 0) {
                remaining -= n;
                if (remaining < 0) throw new IOException("Fichier trop volumineux");
            }
            return n;
        }
    }
}
