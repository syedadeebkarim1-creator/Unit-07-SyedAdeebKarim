package com.kilnstead.makersweek.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.models.PassportEntry;
import com.kilnstead.makersweek.models.PassportExportItem;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link RecyclerView.Adapter} binding {@link PassportExportItem} cards in {@code PassportActivity},
 * displaying stamp state, bookmark state, session status, and personal notes.
 */
public class PassportAdapter extends RecyclerView.Adapter<PassportAdapter.PassportViewHolder> {

    public interface OnPassportItemClickListener {
        void onPassportItemClick(PassportExportItem item);
    }

    private final List<PassportExportItem> items = new ArrayList<>();
    private final OnPassportItemClickListener clickListener;

    public PassportAdapter(OnPassportItemClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void submitList(List<PassportExportItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PassportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_passport_entry, parent, false);
        return new PassportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PassportViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class PassportViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTime;
        private final ImageView ivStamped;
        private final ImageView ivSaved;
        private final TextView tvTitle;
        private final TextView tvVenue;
        private final TextView tvBadgeStamp;
        private final TextView tvBadgeSaved;
        private final TextView tvBadgeStatus;
        private final TextView tvStampedTime;
        private final TextView tvNote;

        PassportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvPassportTime);
            ivStamped = itemView.findViewById(R.id.ivPassportStamped);
            ivSaved = itemView.findViewById(R.id.ivPassportSaved);
            tvTitle = itemView.findViewById(R.id.tvPassportTitle);
            tvVenue = itemView.findViewById(R.id.tvPassportVenue);
            tvBadgeStamp = itemView.findViewById(R.id.tvPassportBadgeStamp);
            tvBadgeSaved = itemView.findViewById(R.id.tvPassportBadgeSaved);
            tvBadgeStatus = itemView.findViewById(R.id.tvPassportBadgeStatus);
            tvStampedTime = itemView.findViewById(R.id.tvPassportStampedTime);
            tvNote = itemView.findViewById(R.id.tvPassportNote);
        }

        void bind(PassportExportItem item, OnPassportItemClickListener listener) {
            Context context = itemView.getContext();
            PassportEntry entry = item.getEntry();

            String timeRange = DateTimeUtils.formatTimeRange(
                    item.getStartTimeUtc(),
                    item.getEndTimeUtc()
            );
            tvTime.setText(item.getDayLabel() + " · " + timeRange);
            tvTitle.setText(item.getSessionTitle());
            tvVenue.setText(item.getVenueName() + " · " + item.getVenueZone());

            ivStamped.setVisibility(entry.isStamped() ? View.VISIBLE : View.GONE);
            tvBadgeStamp.setVisibility(entry.isStamped() ? View.VISIBLE : View.GONE);
            ivSaved.setVisibility(entry.isBookmarked() ? View.VISIBLE : View.GONE);
            tvBadgeSaved.setVisibility(entry.isBookmarked() ? View.VISIBLE : View.GONE);

            if (entry.isStamped() && entry.getStampedAtUtc() != null) {
                tvStampedTime.setVisibility(View.VISIBLE);
                tvStampedTime.setText(context.getString(
                        R.string.label_stamp_verified_time,
                        DateTimeUtils.formatDateTime(entry.getStampedAtUtc())
                ));
            } else {
                tvStampedTime.setVisibility(View.GONE);
            }

            if (!item.isSessionActive()) {
                tvBadgeStatus.setVisibility(View.VISIBLE);
                tvBadgeStatus.setText(R.string.status_archived);
                tvBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_on_surface_muted));
            } else if (Constants.SESSION_STATUS_CANCELLED.equals(item.getSessionStatus())) {
                tvBadgeStatus.setVisibility(View.VISIBLE);
                tvBadgeStatus.setText(R.string.status_cancelled);
                tvBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_error_fg));
            } else if (Constants.SESSION_STATUS_RESCHEDULED.equals(item.getSessionStatus())) {
                tvBadgeStatus.setVisibility(View.VISIBLE);
                tvBadgeStatus.setText(R.string.status_rescheduled);
                tvBadgeStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_warning_fg));
            } else {
                tvBadgeStatus.setVisibility(View.GONE);
            }

            String note = entry.getPersonalNote();
            if (note != null && !note.trim().isEmpty()) {
                tvNote.setVisibility(View.VISIBLE);
                tvNote.setText(context.getString(R.string.passport_note_label, note.trim()));
            } else {
                tvNote.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPassportItemClick(item);
                }
            });
        }
    }
}

