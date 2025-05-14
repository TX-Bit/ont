package com.example.ont;

import static androidx.constraintlayout.helper.widget.MotionEffect.TAG;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class VideoToFrames {

    public static File[] extractFrames(String videoPath) throws IOException {
        List<File> savedFrames = new ArrayList<>();
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        retriever.setDataSource(videoPath);

        String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
        long timeInMillisec = Long.parseLong(time);
        long frameInterval = 1000;

        for (long t = 0; t < timeInMillisec; t += frameInterval) {
            Bitmap bitmap = retriever.getFrameAtTime(t * 1000, MediaMetadataRetriever.OPTION_CLOSEST);
            if (bitmap != null) {
                File frameFile = saveBitmap(bitmap, "frame_" + t + ".jpg");
                if (frameFile != null) savedFrames.add(frameFile);
            }
        }

        retriever.release();
        return savedFrames.toArray(new File[0]);
    }

    private static File saveBitmap(Bitmap bitmap, String fileName) {
        File outputDir = new File(Environment.getExternalStorageDirectory(), "ExtractedFrames");
        if (!outputDir.exists()) outputDir.mkdirs();

        File outFile = new File(outputDir, fileName);
        try (FileOutputStream out = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            Log.d("VideoToFrames", "Saved: " + outFile.getAbsolutePath());
            return outFile;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
