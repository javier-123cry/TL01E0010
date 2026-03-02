package com.example.tl01e0010;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class Contactos_Adaptador extends RecyclerView.Adapter<Contactos_Adaptador.ContactoViewHolder> {

    private List<Contactos> listaContactos;
    private OnItemClickListener listener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public interface OnItemClickListener {
        void onItemClick(Contactos contacto);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public Contactos_Adaptador(List<Contactos> listaContactos) {
        this.listaContactos = listaContactos;
    }

    @NonNull
    @Override
    public ContactoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contacto, parent, false);
        return new ContactoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactoViewHolder holder, int position) {
        Contactos contacto = listaContactos.get(position);
        holder.txtDetalle.setText(contacto.getNombres() + " | " + contacto.getTelefono());

        if (selectedPosition == position) {
            holder.itemView.setBackgroundColor(Color.parseColor("#3F51B5"));
        } else {
            if (position % 2 == 0) {
                holder.itemView.setBackgroundColor(Color.parseColor("#4285F4"));
            } else {
                holder.itemView.setBackgroundColor(Color.WHITE);
            }
            holder.txtDetalle.setTextColor(Color.BLACK);
        }

        holder.itemView.setOnClickListener(v -> {
            int previousSelected = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(previousSelected);
            notifyItemChanged(selectedPosition);

            if (listener != null) {
                listener.onItemClick(contacto);
            }
        });
    }

    @Override
    public int getItemCount() {
        return listaContactos.size();
    }

    public static class ContactoViewHolder extends RecyclerView.ViewHolder {
        TextView txtDetalle;

        public ContactoViewHolder(@NonNull View itemView) {
            super(itemView);
            txtDetalle = itemView.findViewById(R.id.txtDetalle);
        }
    }
}
