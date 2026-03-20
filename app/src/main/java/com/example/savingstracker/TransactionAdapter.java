package com.example.savingstracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private List<SavingsEntry> transactions;
    private String currencySymbol;

    public TransactionAdapter(List<SavingsEntry> transactions, String currencySymbol) {
        this.transactions = transactions;
        this.currencySymbol = currencySymbol;
    }

    public void setCurrencySymbol(String currencySymbol) {
        this.currencySymbol = currencySymbol;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        SavingsEntry entry = transactions.get(position);
        
        holder.tvSource.setText(entry.source.isEmpty() ? (entry.isWithdrawal ? "Withdrawal" : "Deposit") : entry.source);
        
        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        holder.tvDate.setText(sdf.format(entry.date));

        if (entry.isWithdrawal) {
            holder.tvAmount.setText("- " + currencySymbol + String.format(Locale.getDefault(), "%.2f", entry.amount));
            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.error));
        } else {
            holder.tvAmount.setText("+ " + currencySymbol + String.format(Locale.getDefault(), "%.2f", entry.amount));
            holder.tvAmount.setTextColor(holder.itemView.getContext().getResources().getColor(R.color.primary));
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvSource, tvDate, tvAmount;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSource = itemView.findViewById(R.id.tvTransactionSource);
            tvDate = itemView.findViewById(R.id.tvTransactionDate);
            tvAmount = itemView.findViewById(R.id.tvTransactionAmount);
        }
    }
}
