package com.kilnstead.makersweek.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.kilnstead.makersweek.R;
import com.kilnstead.makersweek.models.Venue;
import com.kilnstead.makersweek.models.VenueSummary;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link RecyclerView.Adapter} binding {@link VenueSummary} rows in {@code VenuesActivity}.
 */
public class VenueAdapter extends RecyclerView.Adapter<VenueAdapter.VenueViewHolder> {

    public interface OnVenueClickListener {
        void onVenueClick(VenueSummary item);
    }

    private final List<VenueSummary> items = new ArrayList<>();
    private final OnVenueClickListener clickListener;

    public VenueAdapter(OnVenueClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void submitList(List<VenueSummary> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VenueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_venue, parent, false);
        return new VenueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VenueViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class VenueViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvZone;
        private final TextView tvName;
        private final TextView tvMeta;
        private final TextView tvAccessBadge;
        private final TextView tvSessionCount;

        VenueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvZone = itemView.findViewById(R.id.tvVenueZone);
            tvName = itemView.findViewById(R.id.tvVenueName);
            tvMeta = itemView.findViewById(R.id.tvVenueMeta);
            tvAccessBadge = itemView.findViewById(R.id.tvVenueAccessBadge);
            tvSessionCount = itemView.findViewById(R.id.tvVenueSessionCount);
        }

        void bind(VenueSummary summary, OnVenueClickListener listener) {
            Context context = itemView.getContext();
            Venue venue = summary.getVenue();

            tvZone.setText(venue.getZone());
            tvName.setText(venue.getName());

            String meta = venue.getMapReference();
            if (!venue.getOpenHours().isEmpty()) {
                meta = meta.isEmpty()
                        ? venue.getOpenHours()
                        : meta + " · " + venue.getOpenHours();
            }
            tvMeta.setText(meta);

            if (venue.isAccessible()) {
                tvAccessBadge.setText(R.string.badge_accessible);
                tvAccessBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.kmw_status_verified_bg));
                tvAccessBadge.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_verified_fg));
            } else {
                tvAccessBadge.setText(R.string.badge_limited_access);
                tvAccessBadge.setBackgroundColor(ContextCompat.getColor(context, R.color.kmw_status_warning_bg));
                tvAccessBadge.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_warning_fg));
            }

            int count = summary.getActiveSessionCount();
            if (count == 0) {
                tvSessionCount.setText(R.string.venue_session_count_zero);
            } else if (count == 1) {
                tvSessionCount.setText(R.string.venue_session_count_one);
            } else {
                tvSessionCount.setText(context.getString(R.string.venue_session_count_other, count));
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onVenueClick(summary);
                }
            });
        }
    }
}

