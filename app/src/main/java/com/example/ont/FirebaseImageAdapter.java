package com.example.ont;

import static com.google.common.collect.Collections2.transform;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;

import java.util.List;

public class FirebaseImageAdapter extends RecyclerView.Adapter<FirebaseImageAdapter.ViewHolder> {
    private final List<String> imageUrls;
    private final OnImageClickListener listener;
    private int selectedPosition = RecyclerView.NO_POSITION;

    public interface OnImageClickListener {
        void onImageClick(String imageUrl, int position);
    }

    public FirebaseImageAdapter(List<String> imageUrls, OnImageClickListener listener) {
        this.imageUrls = imageUrls;
        this.listener = listener;
    }

    public void setSelectedPosition(int position) {
        int previous = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(previous);
        notifyItemChanged(position);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        public ViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.itemImageView);
        }
    }

    @NonNull
    @Override
    public FirebaseImageAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_image, parent, false);
        return new ViewHolder(view);
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    @Override
    public void onBindViewHolder(@NonNull FirebaseImageAdapter.ViewHolder holder, int position) {
        String imageUrl = imageUrls.get(position);
        Glide.with(holder.imageView.getContext())
                .load(imageUrl)
                .transform(new RoundedCorners(40))
                .into(holder.imageView);

        holder.imageView.setOnClickListener(v -> {
            if (listener != null) listener.onImageClick(imageUrl, position);
        });
        FrameLayout frame = (FrameLayout) holder.itemView.findViewById(R.id.itemFrameLayout);
        if (position == selectedPosition) {
            frame.setForeground(holder.itemView.getContext().getDrawable(R.drawable.selected_border));
        } else {
            frame.setForeground(null);
        }
    }

    @Override
    public int getItemCount() {
        return imageUrls.size();
    }
}
