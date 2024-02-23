package com.example.ont;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.fragment.app.DialogFragment;

public class ImageViewDialogFragment extends DialogFragment {

    private Bitmap image;
    private TextView resultTextView;
    private TextView confidenceTextView;

    public ImageViewDialogFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_image_view_dialog, container, false);

        ImageView imageView = view.findViewById(R.id.imageViewPopup);
        imageView.setImageBitmap(image);
        Button button1 = new Button(getContext());
        button1.setText("Close");
        button1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dismiss();
            }
        });


        Button button2 = new Button(getContext());
        button2.setText("Recognize");
        button2.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Lisää toiminnallisuus, joka suoritetaan Recognize-painiketta painettaessa
            }
        });


        resultTextView = view.findViewById(R.id.result);
        confidenceTextView = view.findViewById(R.id.confidence);

        return view;
    }

    public void setImage(Bitmap image) {
        this.image = image;
        if (getView() != null) {
            ImageView imageView = getView().findViewById(R.id.imageViewPopup);
            imageView.setImageBitmap(image);
        }
    }

    public void setResult(String result, String confidence) {
        if (resultTextView != null && confidenceTextView != null) {
            resultTextView.setText(result);
            confidenceTextView.setText(confidence);
        }
    }
}
