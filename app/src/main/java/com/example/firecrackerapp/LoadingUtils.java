package com.example.firecrackerapp;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;

public class LoadingUtils {

    private static Dialog dialog;

    public static void show(Context context) {
        // Prevent stacking multiple dialogs
        if (dialog != null && dialog.isShowing()) {
            return;
        }

        dialog = new Dialog(context);
        dialog.setContentView(R.layout.dialog_loading);
        dialog.setCancelable(false); // User cannot click outside to close

        // Remove the default ugly white box background
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        // START THE ANIMATION
        ImageView img = dialog.findViewById(R.id.imgLoading);
        Animation rotation = AnimationUtils.loadAnimation(context, R.anim.rotate_chakkar);
        img.startAnimation(rotation);

        dialog.show();
    }

    public static void hide() {
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
            dialog = null;
        }
    }
}