package com.example.ont;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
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
        Button recognizeAgain = view.findViewById(R.id.buttonRecognizeAgain);
        Button close = view.findViewById(R.id.buttonClose);
        Button ok = view.findViewById(R.id.buttonOK);

        imageView.setImageBitmap(image);

        close.setText("Close");
        close.setOnClickListener(v -> {
            dismiss();
        });

        recognizeAgain.setText("Recognize again");
        recognizeAgain.setOnClickListener(v -> {
            if (getContext() instanceof MainActivity) {
                ((MainActivity) getContext()).openCamera();
            }
        });

        ok.setOnClickListener(v -> {
            // Luo uusi intent
            Intent intent = new Intent(getContext(), MenuActivity.class);

            // Haetaan tunnistettu laitetyyppi
            String detectedDeviceType = resultTextView.getText().toString();
            if (!detectedDeviceType.isEmpty()) {
                // Etsitään laitetyypin indeksi taulukosta
                int deviceIndex = -1;
                for (int i = 0; i < MainActivity.Devices.devices.length; i++) {
                    if (MainActivity.Devices.devices[i][0].equalsIgnoreCase(detectedDeviceType)) {
                        deviceIndex = i;
                        break;
                    }
                }
                if (deviceIndex != -1) {

                    // Laitetyyppi löytyi, lisätään tiedot intenttiin
                    intent.putExtra("deviceType", MainActivity.Devices.devices[deviceIndex][0]); // Laitteen tyyppi
                    intent.putExtra("deviceBrand", MainActivity.Devices.devices[deviceIndex][1]); // Laitteen merkki
                    intent.putExtra("deviceModel", MainActivity.Devices.devices[deviceIndex][2]); // Laitteen malli
                }
            }

            // Siirry MenuActivityyn
            startActivity(intent);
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
