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
import com.kilnstead.makersweek.models.Session;
import com.kilnstead.makersweek.models.SessionListItem;
import com.kilnstead.makersweek.utils.Constants;
import com.kilnstead.makersweek.utils.DateTimeUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link RecyclerView.Adapter} binding {@link SessionListItem} rows in {@code ProgrammeActivity}.
 */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {

    public interface OnSessionClickListener {
        void onSessionClick(SessionListItem item);
    }

    private final List<SessionListItem> items = new ArrayList<>();
    private final OnSessionClickListener clickListener;

    public SessionAdapter(OnSessionClickListener clickListener) {
        this.clickListener = clickListener;
    }

    public void submitList(List<SessionListItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SessionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SessionViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class SessionViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTime;
        private final ImageView ivStamped;
        private final ImageView ivSaved;
        private final TextView tvTitle;
        private final TextView tvMaker;
        private final TextView tvVenue;
        private final TextView tvCategory;
        private final TextView tvStatus;

        SessionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvSessionTime);
            ivStamped = itemView.findViewById(R.id.ivSessionStamped);
            ivSaved = itemView.findViewById(R.id.ivSessionSaved);
            tvTitle = itemView.findViewById(R.id.tvSessionTitle);
            tvMaker = itemView.findViewById(R.id.tvSessionMaker);
            tvVenue = itemView.findViewById(R.id.tvSessionVenue);
            tvCategory = itemView.findViewById(R.id.tvSessionCategory);
            tvStatus = itemView.findViewById(R.id.tvSessionStatus);
        }

        void bind(SessionListItem item, OnSessionClickListener listener) {
            Context context = itemView.getContext();
            Session session = item.getSession();

            String timeRange = DateTimeUtils.formatTimeRange(
                    session.getStartTimeUtc(),
                    session.getEndTimeUtc()
            );
            tvTime.setText(session.getDayLabel() + " · " + timeRange);
            tvTitle.setText(session.getTitle());
            tvMaker.setText(context.getString(R.string.label_hosted_by, session.getMakerName()));
            tvVenue.setText(item.getVenueName() + " · " + item.getVenueZone());
            tvCategory.setText(session.getCategory());

            ivSaved.setVisibility(item.isBookmarked() ? View.VISIBLE : View.GONE);
            ivStamped.setVisibility(item.isStamped() ? View.VISIBLE : View.GONE);

            if (!session.isActive()) {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(R.string.status_archived);
                tvStatus.setBackgroundColor(ContextCompat.getColor(context, R.color.kmw_surface_subtle));
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_on_surface_muted));
            } else if (Constants.SESSION_STATUS_CANCELLED.equals(session.getStatus())) {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(R.string.status_cancelled);
                tvStatus.setBackgroundColor(ContextCompat.getColor(context, R.color.kmw_status_error_bg));
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_error_fg));
            } else if (Constants.SESSION_STATUS_RESCHEDULED.equals(session.getStatus())) {
                tvStatus.setVisibility(View.VISIBLE);
                tvStatus.setText(R.string.status_rescheduled);
                tvStatus.setBackgroundColor(ContextCompat.getColor(context, R.color.kmw_status_warning_bg));
                tvStatus.setTextColor(ContextCompat.getColor(context, R.color.kmw_status_warning_fg));
            } else {
                tvStatus.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSessionClick(item);
                }
            });
        }
    }
}

