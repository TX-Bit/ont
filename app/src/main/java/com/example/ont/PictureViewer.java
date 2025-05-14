package com.example.ont;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class PictureViewer extends AppCompatActivity {
    private int maxImageIndex;
    private int firstImageIndex;
    private int currentImageIndex;

    private ImageView imageView;
    private GestureDetector gestureDetector;

    // Tämä on Satron-painetunnistimen käyttöönoton opastukseen liittyvä luokka. Näytetään kuvia


    @SuppressLint({"MissingInflatedId", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sivu);

        imageView = findViewById(R.id.imageView);
        Button previousButton = findViewById(R.id.previousButton);
        Button nextButton = findViewById(R.id.nextButton);
        Button manualButton = findViewById(R.id.manualButton);

        gestureDetector = new GestureDetector(this, new SwipeGestureListener());

        Intent intent = getIntent();
        if (intent.hasExtra("valittuLaiteNimi")) {
            String valittuLaiteNimi = intent.getStringExtra("valittuLaiteNimi");

            if ("Satron VC".equals(valittuLaiteNimi)) {
                firstImageIndex = 1;
                maxImageIndex = 8;
                currentImageIndex = 1;
            }

            if ("Consistency".equals(valittuLaiteNimi)) {
                firstImageIndex = 101;
                maxImageIndex = 107;
                currentImageIndex = 101;
            }

            if ("Channel-2".equals(valittuLaiteNimi)) {
                firstImageIndex = 201;
                maxImageIndex = 216;
                currentImageIndex = 201;
            }
        }

        showImage(currentImageIndex);
        updatePreviousButtonState();

        Button playVideoButton = findViewById(R.id.videoButton);
        playVideoButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(PictureViewer.this, VideoPlayerActivity.class);
                startActivity(intent);
            }
        });

        previousButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentImageIndex != firstImageIndex) {
                    currentImageIndex--;
                    showImage(currentImageIndex);
                    updatePreviousButtonState();
                }
            }
        });

        nextButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (currentImageIndex != maxImageIndex) {
                    currentImageIndex++;
                    showImage(currentImageIndex);
                    updatePreviousButtonState();
                }
            }
        });

        manualButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(PictureViewer.this, PDFview.class);
                startActivity(intent);
            }
        });

        imageView.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                gestureDetector.onTouchEvent(event);
                return true;
            }
        });
    }

    private void showImage(int imageIndex) {
        try {
            int imageResourceId = getResources().getIdentifier(
                    "dia" + imageIndex, "drawable", getPackageName());
            imageView.setImageResource(imageResourceId);

            Button videoButton = findViewById(R.id.videoButton);

            // Tarkista kuvaIndex ja aseta videoFileName sen perusteella
            String videoFileName = getVideoFileName(imageIndex);

            if (videoFileName != null) {
                videoButton.setVisibility(View.VISIBLE);

                videoButton.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent videoIntent = new Intent(PictureViewer.this, VideoPlayerActivity.class);
                        videoIntent.putExtra("videoFileName", videoFileName);
                        startActivity(videoIntent);
                    }
                });
            } else {
                videoButton.setVisibility(View.GONE);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updatePreviousButtonState() {
        Button previousButton = findViewById(R.id.previousButton);
        Button nextButton = findViewById(R.id.nextButton);

        previousButton.setClickable(currentImageIndex != firstImageIndex);
        previousButton.setEnabled(currentImageIndex != firstImageIndex);

        if (currentImageIndex == maxImageIndex) {
            nextButton.setText("Finish");
            nextButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
        } else {
            nextButton.setText("Next");
            nextButton.setClickable(true);
            nextButton.setEnabled(true);
            nextButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (currentImageIndex != maxImageIndex) {
                        currentImageIndex++;
                        showImage(currentImageIndex);
                        updatePreviousButtonState();
                    } else {
                        finish();
                    }
                }
            });
        }
    }


    private String getVideoFileName(int imageIndex) {
        // Tarkista kuvaIndex ja palauta oikea videoFileName
        if (imageIndex == 7) {
            return "range_setup";
        } else if (imageIndex == 105) {
            return "new_sample";
        } else if (imageIndex == 106) {
            return "saving_results";
        } else if (imageIndex == 107) {
            return "2point_calibration";
        } else {
            return null;  // Palauta null, jos ei ole liitettyä videota tälle kuvalle
        }
    }

    private class SwipeGestureListener extends GestureDetector.SimpleOnGestureListener {
        private static final int SWIPE_THRESHOLD = 100;
        private static final int SWIPE_VELOCITY_THRESHOLD = 100;

        @Override
        public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
            float distanceX = e2.getX() - e1.getX();
            float distanceY = e2.getY() - e1.getY();

            if (Math.abs(distanceX) > Math.abs(distanceY) &&
                    Math.abs(distanceX) > SWIPE_THRESHOLD &&
                    Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                if (distanceX > 0) {
                    // Swipe oikealle, mene seuraavaan kuvaan
                    if (currentImageIndex != firstImageIndex) {
                        currentImageIndex--;
                        showImage(currentImageIndex);
                        updatePreviousButtonState();
                    }
                } else {
                    // Swipe vasemmalle, mene edelliseen kuvaan
                    if (currentImageIndex != maxImageIndex) {
                        currentImageIndex++;
                        showImage(currentImageIndex);
                        updatePreviousButtonState();
                    }
                }
                return true;
            }
            return false;
        }
    }
}
