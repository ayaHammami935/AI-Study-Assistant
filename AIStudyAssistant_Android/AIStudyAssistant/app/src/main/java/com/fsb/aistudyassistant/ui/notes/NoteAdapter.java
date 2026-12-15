package com.fsb.aistudyassistant.ui.notes;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.fsb.aistudyassistant.R;
import com.fsb.aistudyassistant.data.model.Note;
import java.util.ArrayList;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.VH> {
    public interface OnNoteClick { void onClick(Note note); }

    private final List<Note> items = new ArrayList<>();
    private final OnNoteClick listener;

    public NoteAdapter(OnNoteClick listener) { this.listener = listener; }

    public void setItems(List<Note> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Note n = items.get(position);
        h.tvTitle.setText(n.title);
        h.tvSubject.setText(n.subjectName != null ? n.subjectName : "Sans matiere");
        h.itemView.setOnClickListener(v -> listener.onClick(n));
    }

    @Override public int getItemCount() { return items.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSubject;
        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvNoteTitle);
            tvSubject = v.findViewById(R.id.tvNoteSubject);
        }
    }
}
