package de.beusterse.abfalllro.controller;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import android.text.format.DateFormat;
import android.view.Display;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

import de.beusterse.abfalllro.R;
import de.beusterse.abfalllro.activities.SettingsActivity;
import de.beusterse.abfalllro.capsules.Can;

/**
 * Updates the UI with given data
 *
 * Created by Felix Beuster
 */
public class UIController {

    private static final int PICKUP_DATE_VISIBLE_MS = 10000;
    private static final int PICKUP_DATE_FADE_MS    = 500;

    // regional order and separators are added by the system
    private static final String PICKUP_DATE_SHORT   = "EEEddMM";
    private static final String PICKUP_DATE_LONG    = "EEEEdMMMM";

    private Activity activity;
    private SharedPreferences pref;

    private ImageView canImage;
    private TextView canText;
    private TextView prevCanBlack;
    private TextView prevCanBlue;
    private TextView prevCanGreen;
    private TextView prevCanYellow;
    private TextView pickupDateText;

    private ArrayList<int[]> cCans;
    private int cError;
    private int[] cPreview;
    private Date[] cPreviewDates;

    private final Runnable fadeOutPickupDate = new Runnable() {
        @Override
        public void run() {
            pickupDateText.animate()
                    .alpha(0f)
                    .setDuration(PICKUP_DATE_FADE_MS)
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            pickupDateText.setVisibility(View.INVISIBLE);
                        }
                    });
        }
    };

    public UIController(Activity activity, SharedPreferences pref) {
        this.activity   = activity;
        this.pref       = pref;
    }

    public void prepare(ArrayList<int[]> cans, int error, int[] preview, Date[] previewDates) {
        cCans           = cans;
        cError          = error;
        cPreview        = preview;
        cPreviewDates   = previewDates;

        canText     = activity.findViewById(R.id.checkInfoTextView);
        canImage    = activity.findViewById(R.id.trashCanImageView);

        prevCanBlack    = activity.findViewById(R.id.prevCanBlackText);
        prevCanBlue     = activity.findViewById(R.id.prevCanBlueText);
        prevCanGreen    = activity.findViewById(R.id.prevCanGreenText);
        prevCanYellow   = activity.findViewById(R.id.prevCanYellowText);
        pickupDateText  = activity.findViewById(R.id.pickupDateTextView);
    }

    public void update() {

        updateLocationInfo();
        updateTrashMainDisplay();
        updatePreviewCans();
        updatePreviewCanActions();
    }

    /**
     * Hides the pickup date right away and stops a pending fade out.
     */
    public void hidePickupDate() {
        cancelPickupDateFadeOut();
        pickupDateText.setVisibility(View.INVISIBLE);
    }

    private void cancelPickupDateFadeOut() {
        pickupDateText.removeCallbacks(fadeOutPickupDate);
        pickupDateText.animate().cancel();
    }

    private void showPickupDate(Date date) {
        cancelPickupDateFadeOut();

        pickupDateText.setText(getPickupDateSentence(date, PICKUP_DATE_SHORT));
        pickupDateText.setContentDescription(getPickupDateSentence(date, PICKUP_DATE_LONG));
        pickupDateText.setAlpha(1f);
        pickupDateText.setVisibility(View.VISIBLE);

        pickupDateText.postDelayed(fadeOutPickupDate, PICKUP_DATE_VISIBLE_MS);
    }

    private String getPickupDateSentence(Date date, String skeleton) {
        var locale   = getTextLocale();
        var pattern  = DateFormat.getBestDateTimePattern(locale, skeleton);

        return activity.getString(R.string.check_pickup_date, new SimpleDateFormat(pattern, locale).format(date));
    }

    /**
     * The app falls back to German texts for all languages but English,
     * dates need to do the same.
     */
    private Locale getTextLocale() {
        var locale   = Locale.getDefault();
        var language = locale.getLanguage();

        if (language.equals("de") || language.equals("en")) {
            return locale;
        }

        return Locale.GERMANY;
    }

    private void updateLocationInfo() {
        TextView genInfo    = activity.findViewById(R.id.curLocationTextView);
        String location     = pref.getString( activity.getString(R.string.pref_key_pickup_town), "" );

        if (location.equals(SettingsActivity.CITY_WITH_STREETS)) {
            location += ", " + pref.getString( activity.getString(R.string.pref_key_pickup_street), "" );
        }

        genInfo.setText(location);
    }

    private void updatePreviewCans() {
        prevCanBlack.setText(   cPreview[0] == -1 ? "" : "" + cPreview[0]);
        prevCanBlue.setText(    cPreview[1] == -1 ? "" : "" + cPreview[1]);
        prevCanGreen.setText(   cPreview[2] == -1 ? "" : "" + cPreview[2]);
        prevCanYellow.setText(  cPreview[3] == -1 ? "" : "" + cPreview[3]);

        if (cPreview[0] == -1) {
            activity.findViewById(R.id.prevCanBlackLayout).setVisibility(View.GONE);
        }

        if (cPreview[1] == -1) {
            activity.findViewById(R.id.prevCanBlueLayout).setVisibility(View.GONE);
        }

        if (cPreview[2] == -1) {
            activity.findViewById(R.id.prevCanGreenLayout).setVisibility(View.GONE);
        }

        if (cPreview[3] == -1) {
            activity.findViewById(R.id.prevCanYellowLayout).setVisibility(View.GONE);
        }
    }

    private void updatePreviewCanActions() {
        setPreviewCanAction(R.id.prevCanBlackLayout, Can.BLACK);
        setPreviewCanAction(R.id.prevCanBlueLayout, Can.BLUE);
        setPreviewCanAction(R.id.prevCanGreenLayout, Can.GREEN);
        setPreviewCanAction(R.id.prevCanYellowLayout, Can.YELLOW);
    }

    private void setPreviewCanAction(int layoutId, int can) {
        final var date = cPreviewDates[can];

        if (date == null) {
            return;
        }

        var canView  = activity.findViewById(layoutId);
        var name     = activity.getResources().getStringArray(R.array.can_names_upper)[can];
        var days     = cPreview[can] == 0
                ? activity.getString(R.string.check_preview_today)
                : activity.getResources().getQuantityString(
                        R.plurals.check_preview_days, cPreview[can], cPreview[can]);

        canView.setContentDescription(name + ", " + days);
        canView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPickupDate(date);
            }
        });
    }

    private void updateTrashMainDisplay() {
        if (cError != -1) {
            updateCanImage(new int[]{R.drawable.can_none_scale});
            canText.setText(activity.getString(cError));

        } else {
            String rawSentence = activity.getResources().getQuantityString(R.plurals.check_can_sentence, cCans.size());

            if (cCans.size() == 1) {
                updateCanImage(new int[]{cCans.get(0)[1]});
                canText.setText( String.format(rawSentence, activity.getString(cCans.get(0)[0])) );

            } else {
                String sCans = "";
                int[] resourceIds = new int[cCans.size()];

                for (int i = 0; i < cCans.size(); i++) {
                    resourceIds[i] = cCans.get(i)[1];

                    sCans += activity.getString(cCans.get(i)[0]);

                    if (i == cCans.size() - 2) {
                        sCans += " und ";
                    } else if (i != cCans.size() - 1) {
                        sCans += ", ";
                    }
                }

                updateCanImage(resourceIds);
                canText.setText( String.format(rawSentence, sCans) );
            }
        }
    }

    private void updateCanImage(int[] resourceIds) {
        Display display = activity.getWindowManager().getDefaultDisplay();
        Point size      = new Point();
        display.getSize(size);

        int margin  = 50;
        int padding = (int) activity.getResources().getDimension(R.dimen.activity_horizontal_margin);
        int width   = size.x - (margin + padding) * 2;
        int height  = width;
        int section = width / resourceIds.length;

        Bitmap drawing  = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas   = new Canvas(drawing);

        for (int i = 0; i < resourceIds.length; i++) {
            int offset = i * section;
            Drawable can            = ContextCompat.getDrawable(activity, resourceIds[i]);
            Bitmap wholeBitmap      = drawableToBitmap(can, width, height);
            Bitmap sectionBitmap    = Bitmap.createBitmap(wholeBitmap, offset, 0, section, height);
            canvas.drawBitmap( sectionBitmap, offset, 0, null );
        }

        canImage.setImageBitmap( drawing );
    }

    private Bitmap drawableToBitmap(Drawable drawable, int w, int h) {
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);

        return bitmap;
    }
}
