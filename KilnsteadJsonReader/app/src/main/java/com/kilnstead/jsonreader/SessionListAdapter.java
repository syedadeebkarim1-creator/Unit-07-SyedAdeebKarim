package com.kilnstead.jsonreader;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link BaseAdapter} using the {@code ViewHolder} pattern to display parsed
 * {@link ProgrammeSession} items efficiently in a {@code ListView} (zero extra dependencies).
 */
public class SessionListAdapter extends BaseAdapter {

    private final List<ProgrammeSession> items = new ArrayList<>();
    private final LayoutInflater inflater;

    public SessionListAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    public void submitList(List<ProgrammeSession> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public ProgrammeSession getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_session, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Context context = convertView.getContext();
        ProgrammeSession session = items.get(position);

        holder.tvIdVenue.setText(context.getString(R.string.session_header, session.getId(), session.getVenue()));
        holder.tvTitle.setText(session.getTitle());
        holder.tvMakerStart.setText(context.getString(
                R.string.session_maker_start,
                session.getMaker(),
                session.getStart()
        ));
        holder.tvDetailsRow.setText(context.getString(
                R.string.session_details_row,
                session.getMinutes(),
                session.getLang(),
                session.getSeats()
        ));
        holder.tvCodeAccess.setText(context.getString(
                R.string.session_code_access,
                session.getStampCode(),
                session.getAccess()
        ));

        return convertView;
    }

    private static final class ViewHolder {
        final TextView tvIdVenue;
        final TextView tvTitle;
        final TextView tvMakerStart;
        final TextView tvDetailsRow;
        final TextView tvCodeAccess;

        ViewHolder(View view) {
            tvIdVenue = view.findViewById(R.id.tvSessionIdVenue);
            tvTitle = view.findViewById(R.id.tvSessionTitle);
            tvMakerStart = view.findViewById(R.id.tvSessionMakerStart);
            tvDetailsRow = view.findViewById(R.id.tvSessionDetailsRow);
            tvCodeAccess = view.findViewById(R.id.tvSessionCodeAccess);
        }
    }
}

