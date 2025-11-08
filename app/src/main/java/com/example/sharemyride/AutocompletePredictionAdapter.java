package com.example.sharemyride;

import android.content.Context;
import android.graphics.Typeface;
import android.text.style.CharacterStyle;
import android.text.style.StyleSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import java.util.List;

public class AutocompletePredictionAdapter extends ArrayAdapter<AutocompletePrediction> implements Filterable {

    private final List<AutocompletePrediction> predictions;
    private static final CharacterStyle STYLE_BOLD = new StyleSpan(Typeface.BOLD);

    public AutocompletePredictionAdapter(Context context, List<AutocompletePrediction> predictions) {
        // Use the new custom layout instead of the default Android one
        super(context, R.layout.custom_autocomplete_item, R.id.text1);
        this.predictions = predictions;
    }

    @Override
    public int getCount() {
        return predictions.size();
    }

    @Override
    public AutocompletePrediction getItem(int position) {
        return predictions.get(position);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View row = super.getView(position, convertView, parent);
        AutocompletePrediction item = getItem(position);

        TextView textView1 = row.findViewById(R.id.text1);
        TextView textView2 = row.findViewById(R.id.text2);

        if (item != null) {
            textView1.setText(item.getPrimaryText(STYLE_BOLD));
            textView2.setText(item.getSecondaryText(null));
        }

        return row;
    }

    @NonNull
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = predictions;
                if (predictions != null) {
                    results.count = predictions.size();
                } else {
                    results.count = 0;
                }
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                if (results != null && results.count > 0) {
                    notifyDataSetChanged();
                } else {
                    notifyDataSetInvalidated();
                }
            }
        };
    }
}