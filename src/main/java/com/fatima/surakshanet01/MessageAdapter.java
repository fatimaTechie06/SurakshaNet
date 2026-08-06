package com.fatima.surakshanet01;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_SENT     = 0;
    private static final int VIEW_RECEIVED = 1;
    private static final int VIEW_SYSTEM   = 2;

    private final List<Message> messages = new ArrayList<>();
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    public int getItemViewType(int position) {
        int type = messages.get(position).getType();
        if (type == Message.TYPE_SENT)   return VIEW_SENT;
        if (type == Message.TYPE_SYSTEM
                || type == Message.TYPE_SOS)    return VIEW_SYSTEM;
        return VIEW_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_SENT) {
            View v = inflater.inflate(R.layout.item_message_sent, parent, false);
            return new SentViewHolder(v);
        } else if (viewType == VIEW_SYSTEM) {
            View v = inflater.inflate(R.layout.item_message_system, parent, false);
            return new SystemViewHolder(v);
        } else {
            View v = inflater.inflate(R.layout.item_message_received, parent, false);
            return new ReceivedViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg  = messages.get(position);
        String  time = timeFormat.format(new Date(msg.getTimestamp()));

        if (holder instanceof SentViewHolder) {
            SentViewHolder h = (SentViewHolder) holder;
            h.tvContent.setText(msg.getContent());
            h.tvTime.setText(time);
        } else if (holder instanceof SystemViewHolder) {
            SystemViewHolder h = (SystemViewHolder) holder;
            h.tvContent.setText(msg.getContent());
            h.tvTime.setText(time);
        } else if (holder instanceof ReceivedViewHolder) {
            ReceivedViewHolder h = (ReceivedViewHolder) holder;
            h.tvSender.setText(msg.getSenderName());
            h.tvContent.setText(msg.getContent());
            h.tvTime.setText(time);
        }
    }

    @Override
    public int getItemCount() { return messages.size(); }

    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void setMessages(List<Message> list) {
        messages.clear();
        messages.addAll(list);
        notifyDataSetChanged();
    }

    // ── ViewHolders ────────────────────────────────────────────────────────

    static class SentViewHolder extends RecyclerView.ViewHolder {
        TextView tvContent, tvTime;
        SentViewHolder(View v) {
            super(v);
            tvContent = v.findViewById(R.id.tvMessageContent);
            tvTime    = v.findViewById(R.id.tvTimestamp);
        }
    }

    static class ReceivedViewHolder extends RecyclerView.ViewHolder {
        TextView tvSender, tvContent, tvTime;
        ReceivedViewHolder(View v) {
            super(v);
            tvSender  = v.findViewById(R.id.tvSenderName);
            tvContent = v.findViewById(R.id.tvMessageContent);
            tvTime    = v.findViewById(R.id.tvTimestamp);
        }
    }

    static class SystemViewHolder extends RecyclerView.ViewHolder {
        TextView tvContent, tvTime;
        SystemViewHolder(View v) {
            super(v);
            tvContent = v.findViewById(R.id.tvMessageContent);
            tvTime    = v.findViewById(R.id.tvTimestamp);
        }
    }
}
