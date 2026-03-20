package com.example.savingstracker;

import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;
import java.util.Locale;

public class GoalAdapter extends RecyclerView.Adapter<GoalAdapter.ViewHolder> {

    private List<SavingGoal> goals;
    private String currencySymbol;
    private OnGoalLongClickListener longClickListener;

    public interface OnGoalLongClickListener {
        void onGoalLongClick(SavingGoal goal, int position);
    }

    public GoalAdapter(List<SavingGoal> goals, String currencySymbol, OnGoalLongClickListener longClickListener) {
        this.goals = goals;
        this.currencySymbol = currencySymbol;
        this.longClickListener = longClickListener;
    }

    public void setCurrencySymbol(String currencySymbol) {
        this.currencySymbol = currencySymbol;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_goal, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SavingGoal goal = goals.get(position);
        holder.tvTitle.setText(goal.getTitle());
        holder.tvProgressText.setText(String.format(Locale.getDefault(), "%s%.2f / %s%.2f", 
                currencySymbol, goal.getCurrentAmount(), currencySymbol, goal.getTargetAmount()));
        
        int percent = (int) ((goal.getCurrentAmount() / goal.getTargetAmount()) * 100);
        holder.pbProgress.setProgress(Math.min(percent, 100));

        // Highlight if complete
        if (goal.getCurrentAmount() >= goal.getTargetAmount()) {
            holder.cardView.setStrokeColor(Color.parseColor("#4CAF50"));
            holder.cardView.setStrokeWidth(4);
            holder.cardView.setCardBackgroundColor(Color.parseColor("#1B5E20")); // Dark Green
        } else {
            holder.cardView.setStrokeColor(Color.parseColor("#333333"));
            holder.cardView.setStrokeWidth(2);
            holder.cardView.setCardBackgroundColor(Color.parseColor("#252525")); // Original card_dark
        }

        if (goal.getImageUri() != null) {
            try {
                holder.ivImage.setImageURI(Uri.parse(goal.getImageUri()));
            } catch (Exception e) {
                holder.ivImage.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.ivImage.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onGoalLongClick(goal, position);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return goals.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivImage;
        TextView tvTitle, tvProgressText;
        ProgressBar pbProgress;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            ivImage = itemView.findViewById(R.id.ivGoalImage);
            tvTitle = itemView.findViewById(R.id.tvGoalTitle);
            tvProgressText = itemView.findViewById(R.id.tvGoalProgressText);
            pbProgress = itemView.findViewById(R.id.pbGoalProgress);
        }
    }
}
