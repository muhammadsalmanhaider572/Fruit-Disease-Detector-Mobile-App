package com.example.multifruitdiseasedetector;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Base64;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Farmer-focused, fully local field-guide app. Disease guidance is based on selected symptoms,
 * never on image inference.
 */
public class MainActivity extends Activity {
    private static final int REQUEST_GALLERY = 41;
    private static final int REQUEST_CAMERA = 42;

    private static final int GREEN = Color.rgb(43, 104, 67);
    private static final int DARK_GREEN = Color.rgb(22, 54, 39);
    private static final int PALE_GREEN = Color.rgb(235, 244, 235);
    private static final int PAGE = Color.rgb(247, 248, 243);
    private static final int INK = Color.rgb(30, 43, 34);
    private static final int MUTED = Color.rgb(105, 119, 108);
    private static final int BORDER = Color.rgb(225, 232, 223);
    private static final int WHITE = Color.WHITE;
    private static final int AMBER = Color.rgb(179, 111, 25);
    private static final int RED = Color.rgb(168, 63, 54);

    private enum Screen { HOME, CHECK, HISTORY, GUIDE, RESULT }

    private Screen screen = Screen.HOME;
    private LinearLayout root;
    private LinearLayout topBar;
    private LinearLayout bottomNav;
    private FrameLayout contentFrame;
    private ScanHistoryStore historyStore;
    private final SymptomGuideEngine guideEngine = new SymptomGuideEngine();
    private final ImageQualityAnalyzer photoAnalyzer = new ImageQualityAnalyzer();
    private String selectedCropId = "apple";
    private String guideCropId = "apple";
    private int checkStep = 0;
    private final Set<String> selectedSymptoms = new LinkedHashSet<>();
    private boolean widespread = false;
    private boolean otherSymptomChecked = false;
    private boolean fruitPhotoConfirmed = false;
    private EditText otherSymptomInput;
    private Bitmap originalBitmap;
    private Bitmap displayedBitmap;
    private ImageQualityAnalyzer.Report imageReport;
    private boolean enhancedPreview = false;
    private SymptomGuideEngine.Diagnosis currentDiagnosis;
    private ScanHistoryStore.ScanRecord openedRecord;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(DARK_GREEN);
        getWindow().setNavigationBarColor(WHITE);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        historyStore = new ScanHistoryStore(this);
        buildShell();
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                int topInset = insets.getSystemWindowInsetTop();
                int bottomInset = insets.getSystemWindowInsetBottom();
                topBar.setPadding(dp(20), dp(12) + topInset, dp(18), dp(12));
                bottomNav.setPadding(dp(8), dp(7), dp(8), dp(6) + bottomInset);
                return insets;
            });
            root.requestApplyInsets();
        }
        showHome();
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PAGE);

        topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(20), dp(12), dp(18), dp(12));
        topBar.setBackgroundColor(DARK_GREEN);
        TextView logo = text("✿", 23, WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(round(PALE_GREEN, 15, null, 0));
        LinearLayout.LayoutParams logoParams = new LinearLayout.LayoutParams(dp(42), dp(42));
        topBar.addView(logo, logoParams);

        LinearLayout brand = column();
        brand.setPadding(dp(11), 0, 0, 0);
        brand.addView(text("ORCHARD CARE", 12, WHITE, true));
        TextView subtitle = text("Multi-fruit field guide", 12, Color.rgb(203, 221, 206), false);
        brand.addView(subtitle);
        topBar.addView(brand, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView help = text("?", 18, WHITE, true);
        help.setGravity(Gravity.CENTER);
        help.setBackground(round(Color.rgb(47, 82, 59), 14, null, 0));
        help.setOnClickListener(v -> showAbout());
        topBar.addView(help, new LinearLayout.LayoutParams(dp(40), dp(40)));
        root.addView(topBar);

        contentFrame = new FrameLayout(this);
        contentFrame.setBackgroundColor(PAGE);
        root.addView(contentFrame, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        bottomNav = new LinearLayout(this);
        bottomNav.setGravity(Gravity.CENTER);
        bottomNav.setPadding(dp(8), dp(7), dp(8), dp(6));
        bottomNav.setBackgroundColor(WHITE);
        bottomNav.addView(navItem("⌂", "Home", Screen.HOME));
        bottomNav.addView(navItem("◎", "Check", Screen.CHECK));
        bottomNav.addView(navItem("◷", "History", Screen.HISTORY));
        bottomNav.addView(navItem("▤", "Guide", Screen.GUIDE));
        root.addView(bottomNav, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(66)));
        setContentView(root);
    }

    private View navItem(String icon, String title, Screen destination) {
        LinearLayout item = column();
        item.setGravity(Gravity.CENTER);
        TextView glyph = text(icon, 19, screen == destination ? GREEN : MUTED, true);
        glyph.setGravity(Gravity.CENTER);
        TextView caption = text(title, 10, screen == destination ? GREEN : MUTED, screen == destination);
        item.addView(glyph);
        item.addView(caption);
        item.setPadding(dp(4), dp(1), dp(4), dp(1));
        item.setOnClickListener(v -> navigate(destination));
        navWeighted(item);
        return item;
    }

    private void navWeighted(View item) {
        // Bottom navigation is rebuilt with four equally sized destinations.
        if (item.getParent() == null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            item.setLayoutParams(lp);
        }
    }

    private void navigate(Screen destination) {
        screen = destination;
        switch (destination) {
            case HOME: showHome(); break;
            case CHECK: checkStep = 0; showCheck(); break;
            case HISTORY: showHistory(); break;
            case GUIDE: showGuide(); break;
            case RESULT: showResult(); break;
        }
    }

    private void setScreenContent(Screen destination, LinearLayout page) {
        screen = destination;
        contentFrame.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setPadding(0, 0, 0, dp(16));
        scroll.addView(page);
        contentFrame.addView(scroll);
    }

    private LinearLayout page() {
        LinearLayout page = column();
        page.setPadding(dp(20), dp(19), dp(20), dp(28));
        return page;
    }

    private void showHome() {
        LinearLayout page = page();
        TextView eyebrow = text("YOUR ORCHARD, IN GOOD HANDS", 11, GREEN, true);
        eyebrow.setLetterSpacing(0.09f);
        page.addView(eyebrow);
        page.addView(gap(8));
        page.addView(text("Healthy plants start\nwith a closer look.", 29, INK, true));
        page.addView(gap(7));
        page.addView(text("A practical field guide for fruit growers.", 14, MUTED, false));
        page.addView(gap(20));

        LinearLayout hero = column();
        hero.setPadding(dp(20), dp(20), dp(20), dp(18));
        hero.setBackground(gradient(DARK_GREEN, GREEN, 25));
        TextView heroTag = text("FIELD CHECK  ·  3 SIMPLE STEPS", 10, Color.rgb(215, 232, 211), true);
        heroTag.setLetterSpacing(0.08f);
        hero.addView(heroTag);
        hero.addView(gap(13));
        hero.addView(text("Notice something\nunusual on your crop?", 23, WHITE, true));
        hero.addView(gap(7));
        hero.addView(text("Add a photo, choose the signs you see, and get a clear care guide.", 13,
                Color.rgb(222, 234, 223), false));
        hero.addView(gap(17));
        hero.addView(action("Start a new check   →", WHITE, DARK_GREEN, true, v -> {
            screen = Screen.CHECK;
            checkStep = 0;
            showCheck();
            rebuildNavigation();
        }));
        page.addView(hero);

        page.addView(gap(18));
        LinearLayout stats = row();
        stats.addView(statCard("7", "fruit groups"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        stats.addView(gapHorizontal(9));
        stats.addView(statCard(String.valueOf(historyStore.count()), "saved checks"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(stats);

        page.addView(gap(21));
        page.addView(sectionTitle("PICK UP WHERE YOU LEFT OFF", "Recent field checks"));
        List<ScanHistoryStore.ScanRecord> recent = historyStore.recent(1);
        if (recent.isEmpty()) {
            LinearLayout empty = card();
            empty.addView(text("Your first check is one tap away.", 15, INK, true));
            empty.addView(gap(5));
            empty.addView(text("Saved results stay on this phone for quick reference.", 12, MUTED, false));
            page.addView(empty);
        } else {
            addHistoryCard(page, recent.get(0));
        }

        page.addView(gap(21));
        page.addView(sectionTitle("FIELD KNOWLEDGE", "Useful before you spray"));
        LinearLayout guideCard = card();
        guideCard.setOrientation(LinearLayout.HORIZONTAL);
        guideCard.setGravity(Gravity.CENTER_VERTICAL);
        TextView bookIcon = text("📗", 25, GREEN, false);
        guideCard.addView(bookIcon);
        LinearLayout guideText = column();
        guideText.setPadding(dp(12), 0, dp(8), 0);
        guideText.addView(text("Browse the crop guide", 15, INK, true));
        guideText.addView(gap(4));
        guideText.addView(text("Common signs, safe next steps and sources.", 12, MUTED, false));
        guideCard.addView(guideText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        guideCard.addView(text("›", 24, GREEN, true));
        guideCard.setOnClickListener(v -> { screen = Screen.GUIDE; showGuide(); rebuildNavigation(); });
        page.addView(guideCard);

        page.addView(gap(15));
        page.addView(note("This guide matches symptoms you select. It does not diagnose from the photo or replace a local plant-health expert."));
        setScreenContent(Screen.HOME, page);
        rebuildNavigation();
    }

    private void showCheck() {
        LinearLayout page = page();
        page.addView(pageHeading("New field check", "A useful guide in three quick steps."));
        page.addView(gap(15));
        page.addView(progressRow(checkStep));
        page.addView(gap(18));
        if (checkStep == 0) renderPhotoAndCrop(page);
        else renderSymptoms(page);
        setScreenContent(Screen.CHECK, page);
        rebuildNavigation();
    }

    private void renderPhotoAndCrop(LinearLayout page) {
        page.addView(sectionTitle("STEP 1 OF 3", "Choose your fruit"));
        page.addView(gap(10));
        List<SymptomGuideEngine.Crop> crops = SymptomGuideEngine.crops();
        for (int i = 0; i < crops.size(); i += 2) {
            LinearLayout row = row();
            addCropTile(row, crops.get(i), selectedCropId);
            row.addView(gapHorizontal(9));
            if (i + 1 < crops.size()) addCropTile(row, crops.get(i + 1), selectedCropId);
            else row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(70), 1));
            page.addView(row);
            page.addView(gap(9));
        }
        page.addView(gap(8));
        page.addView(sectionTitle("ADD A PHOTO", "Optional for the symptom guide"));
        page.addView(gap(8));

        LinearLayout photoCard = card();
        if (displayedBitmap == null) {
            TextView icon = text("📷", 28, GREEN, false);
            icon.setGravity(Gravity.CENTER);
            photoCard.addView(icon);
            photoCard.addView(gap(7));
            TextView title = text("Show the affected fruit", 15, INK, true);
            title.setGravity(Gravity.CENTER);
            photoCard.addView(title);
            TextView sub = text("Take or choose a close photo of the affected fruit only. Keep leaves and other objects out of frame.", 12, MUTED, false);
            sub.setGravity(Gravity.CENTER);
            photoCard.addView(sub);
            LinearLayout actions = row();
            actions.addView(action("Choose photo", GREEN, WHITE, true, v -> openGallery()));
            actions.addView(gapHorizontal(8));
            actions.addView(action("Take photo", PALE_GREEN, GREEN, true, v -> openCamera()));
            photoCard.addView(gap(12));
            photoCard.addView(actions);
        } else {
            ImageView preview = new ImageView(this);
            preview.setImageBitmap(displayedBitmap);
            preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            preview.setContentDescription("Selected fruit photo, shown for quality review only");
            preview.setBackground(round(PALE_GREEN, 18, null, 0));
            photoCard.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(190)));
            photoCard.addView(gap(10));
            String grade = imageReport == null ? "Photo added" : imageReport.grade;
            photoCard.addView(text((enhancedPreview ? "Enhanced preview · " : "") + grade, 14,
                    imageReport != null && imageReport.tips.size() > 1 ? AMBER : GREEN, true));
            if (imageReport != null) {
                for (String tip : imageReport.tips) {
                    photoCard.addView(gap(4));
                    photoCard.addView(text("• " + tip, 12, MUTED, false));
                }
                LinearLayout metrics = row();
                metrics.addView(metric("Light", imageReport.brightness + "/255"));
                metrics.addView(gapHorizontal(7));
                metrics.addView(metric("Detail", imageReport.sharpness + "/100"));
                photoCard.addView(gap(10));
                photoCard.addView(metrics);
            }
            LinearLayout actions = row();
            actions.addView(action("Replace photo", PALE_GREEN, GREEN, false, v -> showPhotoOptions()));
            actions.addView(gapHorizontal(8));
            actions.addView(action(enhancedPreview ? "Original" : "Improve clarity", GREEN, WHITE, true, v -> toggleEnhancement()));
            photoCard.addView(gap(11));
            photoCard.addView(actions);
        }
        page.addView(photoCard);
        if (displayedBitmap != null) {
            CheckBox fruitPhotoCheck = new CheckBox(this);
            fruitPhotoCheck.setText("I confirm this photo shows the selected fruit and its symptoms.");
            fruitPhotoCheck.setTextColor(INK);
            fruitPhotoCheck.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
            fruitPhotoCheck.setChecked(fruitPhotoConfirmed);
            fruitPhotoCheck.setOnCheckedChangeListener((button, checked) -> fruitPhotoConfirmed = checked);
            page.addView(fruitPhotoCheck);
        }
        page.addView(gap(10));
        page.addView(note("Use a close photo of the fruit only. The app cannot automatically recognize whether an image contains fruit; photo checks measure light, contrast and focus only."));
        page.addView(gap(17));
        page.addView(action("Continue to symptom check   →", GREEN, WHITE, true, v -> {
            if (displayedBitmap != null && !fruitPhotoConfirmed) {
                Toast.makeText(this, "Please confirm the photo shows the selected fruit.", Toast.LENGTH_SHORT).show();
                return;
            }
            checkStep = 1;
            showCheck();
        }));
        page.addView(gap(9));
        page.addView(text("No photo? You can still use the symptom guide.", 12, MUTED, false));
    }

    private void addCropTile(LinearLayout parent, SymptomGuideEngine.Crop crop, String selectedId) {
        boolean selected = crop.id.equals(selectedId);
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(12), dp(10), dp(10), dp(10));
        tile.setBackground(round(selected ? PALE_GREEN : WHITE, 17, selected ? GREEN : BORDER, selected ? 2 : 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(70), 1);
        tile.addView(text(crop.emoji + "   " + crop.name, 15, selected ? GREEN : INK, true));
        tile.addView(gap(3));
        tile.addView(text(crop.description, 10, MUTED, false));
        tile.setOnClickListener(v -> {
            selectedCropId = crop.id;
            selectedSymptoms.clear();
            otherSymptomChecked = false;
            fruitPhotoConfirmed = false;
            showCheck();
        });
        parent.addView(tile, lp);
    }

    private void renderSymptoms(LinearLayout page) {
        page.addView(sectionTitle("STEP 2 OF 3", "What signs do you see?"));
        page.addView(gap(6));
        SymptomGuideEngine.Crop crop = SymptomGuideEngine.crop(selectedCropId);
        page.addView(text(crop.emoji + "  " + crop.name + "  ·  Select every sign you notice.", 13, MUTED, false));
        page.addView(gap(12));

        LinearLayout checklist = card();
        for (SymptomGuideEngine.Symptom symptom : SymptomGuideEngine.symptomsForCrop(selectedCropId)) {
            CheckBox box = new CheckBox(this);
            box.setText(symptom.label);
            box.setTextSize(14);
            box.setTextColor(INK);
            box.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
            box.setPadding(dp(3), dp(3), dp(2), dp(3));
            box.setChecked(selectedSymptoms.contains(symptom.id));
            box.setOnCheckedChangeListener((button, checked) -> {
                if (checked) selectedSymptoms.add(symptom.id); else selectedSymptoms.remove(symptom.id);
            });
            checklist.addView(box);
        }
        page.addView(checklist);
        CheckBox otherSymptom = new CheckBox(this);
        otherSymptom.setText("Other fruit symptom");
        otherSymptom.setTextSize(14);
        otherSymptom.setTextColor(INK);
        otherSymptom.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
        otherSymptom.setChecked(otherSymptomChecked);
        otherSymptom.setOnCheckedChangeListener((button, checked) -> {
            otherSymptomChecked = checked;
            if (otherSymptomInput != null) otherSymptomInput.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
        page.addView(otherSymptom);
        otherSymptomInput = new EditText(this);
        otherSymptomInput.setHint("Describe another symptom on the fruit");
        otherSymptomInput.setTextSize(14);
        otherSymptomInput.setTextColor(INK);
        otherSymptomInput.setSingleLine(false);
        otherSymptomInput.setMinLines(2);
        otherSymptomInput.setGravity(Gravity.TOP | Gravity.START);
        otherSymptomInput.setPadding(dp(13), dp(11), dp(13), dp(11));
        otherSymptomInput.setBackground(round(WHITE, 14, BORDER, 1));
        otherSymptomInput.setVisibility(otherSymptomChecked ? View.VISIBLE : View.GONE);
        page.addView(otherSymptomInput);
        page.addView(gap(15));
        page.addView(sectionTitle("HOW MANY FRUITS ARE AFFECTED?", "This helps set attention level."));
        page.addView(gap(7));
        RadioGroup spread = new RadioGroup(this);
        spread.setOrientation(LinearLayout.VERTICAL);
        spread.setBackground(round(WHITE, 18, BORDER, 1));
        spread.setPadding(dp(12), dp(6), dp(12), dp(6));
        RadioButton few = radio("One or a few fruits", !widespread);
        RadioButton many = radio("Many fruits, or symptoms spreading quickly", widespread);
        few.setOnClickListener(v -> widespread = false);
        many.setOnClickListener(v -> widespread = true);
        spread.addView(few);
        spread.addView(many);
        page.addView(spread);
        page.addView(gap(10));
        page.addView(note("A rule match is only a starting point. Similar signs can come from pests, weather or nutrient stress."));
        page.addView(gap(17));
        page.addView(action("Build my field guide   →", GREEN, WHITE, true, v -> runDiagnosis()));
        page.addView(gap(8));
        page.addView(action("← Back to photo & fruit", PALE_GREEN, GREEN, false, v -> {
            checkStep = 0;
            showCheck();
        }));
    }

    private RadioButton radio(String label, boolean checked) {
        RadioButton radio = new RadioButton(this);
        radio.setText(label);
        radio.setTextSize(14);
        radio.setTextColor(INK);
        radio.setButtonTintList(android.content.res.ColorStateList.valueOf(GREEN));
        radio.setChecked(checked);
        return radio;
    }

    private void runDiagnosis() {
        if (selectedSymptoms.isEmpty() && !otherSymptomChecked) {
            Toast.makeText(this, "Select a fruit symptom or add another symptom.", Toast.LENGTH_SHORT).show();
            return;
        }
        Set<String> reportSymptoms = new LinkedHashSet<>(selectedSymptoms);
        if (otherSymptomChecked) {
            String description = otherSymptomInput == null ? "" : otherSymptomInput.getText().toString().trim();
            if (description.isEmpty()) {
                Toast.makeText(this, "Describe the other fruit symptom or uncheck it.", Toast.LENGTH_SHORT).show();
                return;
            }
            reportSymptoms.add("other:" + Base64.encodeToString(description.getBytes(java.nio.charset.StandardCharsets.UTF_8), Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING));
        }
        currentDiagnosis = SymptomGuideEngine.diagnose(selectedCropId, reportSymptoms, widespread);
        openedRecord = null;
        historyStore.save(currentDiagnosis, new ArrayList<>(reportSymptoms));
        screen = Screen.RESULT;
        showResult();
        rebuildNavigation();
    }

    private void showResult() {
        if (currentDiagnosis == null) {
            showHome();
            return;
        }
        LinearLayout page = page();
        page.addView(pageHeading("Your field guide", "Based on the signs you selected."));
        page.addView(gap(13));

        LinearLayout badgeRow = row();
        badgeRow.addView(pill("SYMPTOM GUIDE", PALE_GREEN, GREEN));
        badgeRow.addView(gapHorizontal(8));
        badgeRow.addView(pill(currentDiagnosis.severity.toUpperCase(Locale.getDefault()),
                currentDiagnosis.needsExpert ? Color.rgb(252, 235, 230) : Color.rgb(255, 246, 222),
                currentDiagnosis.needsExpert ? RED : AMBER));
        page.addView(badgeRow);
        page.addView(gap(7));
        page.addView(text("Attention is estimated from the signs selected and how widely symptoms have spread.", 11, MUTED, false));
        page.addView(gap(12));

        if (currentDiagnosis.primary == null) {
            LinearLayout resultCard = card();
            resultCard.addView(text("No close match in this guide", 23, INK, true));
            resultCard.addView(gap(8));
            resultCard.addView(text("The selected signs do not strongly match the covered conditions for "
                    + SymptomGuideEngine.crop(currentDiagnosis.cropId).name + ". They may be caused by a pest, weather or nutrient issue.", 14, MUTED, false));
            resultCard.addView(gap(14));
            resultCard.addView(text("What to do now", 15, INK, true));
            addBullets(resultCard, java.util.Arrays.asList(
                    "Take a close, well-lit photo of the affected fruit only.",
                    "Check whether the same pattern appears on nearby plants.",
                    "Ask a local agriculture officer or plant pathologist to inspect the crop."
            ));
            page.addView(resultCard);
        } else {
            SymptomGuideEngine.Disease disease = currentDiagnosis.primary;
            LinearLayout titleCard = card();
            TextView cropLabel = text(SymptomGuideEngine.crop(currentDiagnosis.cropId).emoji + "  "
                    + SymptomGuideEngine.crop(currentDiagnosis.cropId).name.toUpperCase(Locale.getDefault()), 11, GREEN, true);
            cropLabel.setLetterSpacing(0.08f);
            titleCard.addView(cropLabel);
            titleCard.addView(gap(9));
            titleCard.addView(text(disease.name, 25, INK, true));
            titleCard.addView(gap(7));
            titleCard.addView(text(disease.description, 14, MUTED, false));
            titleCard.addView(gap(13));

            LinearLayout explanation = row();
            explanation.setPadding(dp(12), dp(10), dp(12), dp(10));
            explanation.setBackground(round(PALE_GREEN, 14, null, 0));
            explanation.addView(text(currentDiagnosis.matchedSigns + " selected sign"
                    + (currentDiagnosis.matchedSigns == 1 ? "" : "s") + " match this guide item.",
                    13, GREEN, true));
            titleCard.addView(explanation);
            page.addView(titleCard);

            page.addView(gap(14));
            page.addView(sectionTitle("YOUR EVIDENCE", "Selected signs · rule matches highlighted"));
            LinearLayout signsCard = card();
            List<String> evidenceIds = currentSymptomIds();
            for (int i = 0; i < currentDiagnosis.observedSigns.size(); i++) {
                String label = currentDiagnosis.observedSigns.get(i);
                boolean matched = i < evidenceIds.size() && disease.signs.contains(evidenceIds.get(i));
                signsCard.addView(text((matched ? "✓  MATCH  " : "○  ") + label, 13,
                        matched ? GREEN : MUTED, matched));
                signsCard.addView(gap(5));
            }
            if (currentDiagnosis.observedSigns.isEmpty()) signsCard.addView(text("No signs saved", 13, MUTED, false));
            page.addView(signsCard);

            page.addView(gap(14));
            page.addView(sectionTitle("TREATMENT & CARE", "Practical next steps for affected fruit"));
            LinearLayout careCard = card();
            addBullets(careCard, disease.care);
            page.addView(careCard);

            page.addView(gap(14));
            page.addView(sectionTitle("PRECAUTIONS", "Reduce spread and protect healthy fruit"));
            LinearLayout preventionCard = card();
            addBullets(preventionCard, disease.precautions);
            page.addView(preventionCard);

            page.addView(gap(14));
            page.addView(sectionTitle("WHY THIS MATCH?", "Transparent rule matching"));
            LinearLayout explainCard = card();
            explainCard.addView(text("This guide compares your selected signs with a small curated symptom list for "
                    + disease.name + ". The matched signs are shown above. It did not classify the photo, and the match count is not a probability.", 13, MUTED, false));
            page.addView(explainCard);

            page.addView(gap(14));
            LinearLayout sourceCard = card();
            sourceCard.addView(text("Reference for further reading", 14, INK, true));
            sourceCard.addView(gap(5));
            sourceCard.addView(text(disease.sourceLabel, 12, GREEN, false));
            sourceCard.addView(gap(9));
            sourceCard.addView(action("Open agriculture reference  ↗", PALE_GREEN, GREEN, true,
                    v -> openSource(disease.sourceUrl)));
            page.addView(sourceCard);

            if (!currentDiagnosis.alternatives.isEmpty()) {
                page.addView(gap(14));
                page.addView(sectionTitle("OTHER POSSIBLE MATCHES", "Compare before taking action"));
                for (SymptomGuideEngine.Disease alternative : currentDiagnosis.alternatives) {
                    LinearLayout alternativeCard = card();
                    alternativeCard.addView(text(alternative.name, 15, INK, true));
                    alternativeCard.addView(gap(4));
                    alternativeCard.addView(text(alternative.description, 12, MUTED, false));
                    page.addView(alternativeCard);
                    page.addView(gap(7));
                }
            }
        }

        page.addView(gap(16));
        page.addView(note("If symptoms are spreading quickly, the plant is dying, or a regulated disease is possible, contact a local agricultural specialist. Follow local pesticide labels and safety rules."));
        page.addView(gap(15));
        page.addView(action("Share field report", GREEN, WHITE, true, v -> shareReport()));
        page.addView(gap(8));
        page.addView(action("Start another check", PALE_GREEN, GREEN, false, v -> {
            screen = Screen.CHECK; checkStep = 0; selectedSymptoms.clear(); otherSymptomChecked = false; fruitPhotoConfirmed = false; originalBitmap = null;
            displayedBitmap = null; imageReport = null; enhancedPreview = false; showCheck(); rebuildNavigation();
        }));
        setScreenContent(Screen.RESULT, page);
        rebuildNavigation();
    }

    private void showHistory() {
        LinearLayout page = page();
        LinearLayout heading = row();
        LinearLayout title = column();
        title.addView(text("Field history", 27, INK, true));
        title.addView(gap(4));
        title.addView(text("Your saved checks are stored on this phone.", 13, MUTED, false));
        heading.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (historyStore.count() > 0) {
            TextView clear = text("Clear", 13, RED, true);
            clear.setGravity(Gravity.CENTER);
            clear.setPadding(dp(12), dp(8), dp(12), dp(8));
            clear.setBackground(round(Color.rgb(252, 235, 230), 13, null, 0));
            clear.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Clear all saved checks?")
                    .setMessage("This removes the reports saved on this phone.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear", (dialog, which) -> { historyStore.clear(); showHistory(); })
                    .show());
            heading.addView(clear);
        }
        page.addView(heading);
        page.addView(gap(17));
        List<ScanHistoryStore.ScanRecord> records = historyStore.recent(100);
        if (records.isEmpty()) {
            LinearLayout empty = card();
            empty.setGravity(Gravity.CENTER);
            empty.addView(text("◷", 36, GREEN, true));
            empty.addView(gap(9));
            empty.addView(text("No field checks saved yet", 17, INK, true));
            empty.addView(gap(5));
            empty.addView(text("Your next symptom guide will be saved here.", 13, MUTED, false));
            empty.addView(gap(13));
            empty.addView(action("Start first check", GREEN, WHITE, true, v -> {
                screen = Screen.CHECK; checkStep = 0; showCheck(); rebuildNavigation();
            }));
            page.addView(empty);
        } else {
            for (ScanHistoryStore.ScanRecord record : records) {
                addHistoryCard(page, record);
                page.addView(gap(9));
            }
        }
        setScreenContent(Screen.HISTORY, page);
        rebuildNavigation();
    }

    private void addHistoryCard(LinearLayout parent, ScanHistoryStore.ScanRecord record) {
        LinearLayout item = card();
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        TextView symbol = text(SymptomGuideEngine.crop(record.cropId).emoji, 25, GREEN, false);
        item.addView(symbol);
        LinearLayout info = column();
        info.setPadding(dp(12), 0, dp(8), 0);
        info.addView(text(record.diseaseName, 14, INK, true));
        info.addView(gap(4));
        info.addView(text(SymptomGuideEngine.crop(record.cropId).name + "  ·  " + record.date, 11, MUTED, false));
        info.addView(gap(5));
        info.addView(pill(record.severity.toUpperCase(Locale.getDefault()), PALE_GREEN, GREEN));
        item.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        item.addView(text("›", 24, GREEN, true));
        item.setOnClickListener(v -> openRecord(record));
        parent.addView(item);
    }

    private List<String> currentSymptomIds() {
        if (openedRecord != null) return openedRecord.symptomIds();
        return new ArrayList<>(selectedSymptoms);
    }

    private void openRecord(ScanHistoryStore.ScanRecord record) {
        openedRecord = record;
        currentDiagnosis = SymptomGuideEngine.restore(record.cropId, record.diseaseId, record.severity, record.symptomIds());
        screen = Screen.RESULT;
        showResult();
        rebuildNavigation();
    }

    private void showGuide() {
        LinearLayout page = page();
        page.addView(pageHeading("Fruit disease guide", "Fruit symptoms, treatment and precautions."));
        page.addView(gap(17));
        page.addView(sectionTitle("SUPPORTED CROPS", "Choose a crop"));
        page.addView(gap(9));
        for (int i = 0; i < SymptomGuideEngine.crops().size(); i += 2) {
            LinearLayout row = row();
            addGuideCrop(row, SymptomGuideEngine.crops().get(i));
            row.addView(gapHorizontal(8));
            if (i + 1 < SymptomGuideEngine.crops().size()) addGuideCrop(row, SymptomGuideEngine.crops().get(i + 1));
            else row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(60), 1));
            page.addView(row);
            page.addView(gap(8));
        }
        SymptomGuideEngine.Crop crop = SymptomGuideEngine.crop(guideCropId);
        page.addView(gap(9));
        page.addView(sectionTitle(crop.emoji + "  " + crop.name.toUpperCase(Locale.getDefault()), "Guide topics"));
        for (SymptomGuideEngine.Disease disease : SymptomGuideEngine.diseasesForCrop(guideCropId)) {
            LinearLayout card = card();
            card.addView(text(disease.name, 16, INK, true));
            card.addView(gap(5));
            card.addView(text(disease.description, 13, MUTED, false));
            card.addView(gap(10));
            card.addView(action("Fruit signs, treatment & precautions", PALE_GREEN, GREEN, false, v -> showDiseaseInfo(disease)));
            page.addView(card);
            page.addView(gap(8));
        }
        page.addView(gap(10));
        page.addView(note("Knowledge cards are educational. Local climate, cultivar, and regulations affect treatment choices."));
        setScreenContent(Screen.GUIDE, page);
        rebuildNavigation();
    }

    private void addGuideCrop(LinearLayout parent, SymptomGuideEngine.Crop crop) {
        boolean selected = crop.id.equals(guideCropId);
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(11), dp(9), dp(9), dp(9));
        tile.setBackground(round(selected ? PALE_GREEN : WHITE, 15, selected ? GREEN : BORDER, selected ? 2 : 1));
        tile.addView(text(crop.emoji + "  " + crop.name, 14, selected ? GREEN : INK, true));
        tile.setOnClickListener(v -> { guideCropId = crop.id; showGuide(); });
        parent.addView(tile, new LinearLayout.LayoutParams(0, dp(54), 1));
    }

    private void showDiseaseInfo(SymptomGuideEngine.Disease disease) {
        LinearLayout content = column();
        content.setPadding(dp(8), dp(4), dp(8), dp(8));
        content.addView(text(disease.description, 14, MUTED, false));
        content.addView(gap(14));
        content.addView(text("Fruit symptoms", 15, INK, true));
        for (String sign : disease.signs) {
            if (!SymptomGuideEngine.isFruitSymptom(sign)) continue;
            content.addView(gap(5));
            content.addView(text("• " + SymptomGuideEngine.symptomLabel(sign), 13, INK, false));
        }
        content.addView(gap(14));
        content.addView(text("Treatment and care", 15, INK, true));
        addBullets(content, disease.care);
        content.addView(gap(12));
        content.addView(text("Precautions", 15, INK, true));
        addBullets(content, disease.precautions);
        content.addView(gap(10));
        content.addView(action("Open source: " + disease.sourceLabel, PALE_GREEN, GREEN, true,
                v -> openSource(disease.sourceUrl)));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        new AlertDialog.Builder(this).setTitle(disease.name).setView(scroll)
                .setPositiveButton("Done", null).show();
    }

    private LinearLayout pageHeading(String title, String subtitle) {
        LinearLayout heading = column();
        heading.addView(text(title, 27, INK, true));
        heading.addView(gap(5));
        heading.addView(text(subtitle, 13, MUTED, false));
        return heading;
    }

    private void rebuildNavigation() {
        // Rebuild only the nav bar so its selected state follows the current screen.
        if (bottomNav == null) return;
        bottomNav.removeAllViews();
        bottomNav.addView(navItem("⌂", "Home", Screen.HOME), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        bottomNav.addView(navItem("◎", "Check", Screen.CHECK), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        bottomNav.addView(navItem("◷", "History", Screen.HISTORY), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        bottomNav.addView(navItem("▤", "Guide", Screen.GUIDE), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
    }

    private void toggleEnhancement() {
        if (originalBitmap == null) return;
        if (displayedBitmap != null && displayedBitmap != originalBitmap && !displayedBitmap.isRecycled()) displayedBitmap.recycle();
        enhancedPreview = !enhancedPreview;
        if (enhancedPreview) {
            displayedBitmap = photoAnalyzer.enhance(originalBitmap, imageReport);
        } else {
            displayedBitmap = originalBitmap;
        }
        showCheck();
    }

    private void showPhotoOptions() {
        String[] options = {"Take a photo", "Choose from gallery"};
        new AlertDialog.Builder(this).setTitle("Add a crop photo").setItems(options, (dialog, which) -> {
            if (which == 0) openCamera(); else openGallery();
        }).show();
    }

    private void openCamera() {
        try {
            startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE), REQUEST_CAMERA);
        } catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No camera app is available.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_GALLERY);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        if (requestCode == REQUEST_CAMERA) {
            Object bitmap = data.getExtras() == null ? null : data.getExtras().get("data");
            if (bitmap instanceof Bitmap) setPhoto((Bitmap) bitmap);
            else Toast.makeText(this, "The camera did not return a photo.", Toast.LENGTH_SHORT).show();
        } else if (requestCode == REQUEST_GALLERY && data.getData() != null) {
            loadPhoto(data.getData());
        }
    }

    private void loadPhoto(Uri uri) {
        try (InputStream stream = getContentResolver().openInputStream(uri)) {
            if (stream == null) throw new IllegalStateException("Unable to open image");
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(stream, null, bounds);
            int sample = 1;
            while (bounds.outWidth / sample > 1800 || bounds.outHeight / sample > 1800) sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            try (InputStream imageStream = getContentResolver().openInputStream(uri)) {
                if (imageStream == null) throw new IllegalStateException("Unable to reopen image");
                Bitmap bitmap = BitmapFactory.decodeStream(imageStream, null, options);
                setPhoto(bitmap);
            }
        } catch (Exception exception) {
            Toast.makeText(this, "Could not open that image. Please choose another.", Toast.LENGTH_LONG).show();
        }
    }

    private void setPhoto(Bitmap bitmap) {
        if (bitmap == null) {
            Toast.makeText(this, "Could not read the photo.", Toast.LENGTH_LONG).show();
            return;
        }
        if (displayedBitmap != null && displayedBitmap != originalBitmap && !displayedBitmap.isRecycled()) displayedBitmap.recycle();
        if (originalBitmap != null && originalBitmap != bitmap && !originalBitmap.isRecycled()) originalBitmap.recycle();
        originalBitmap = bitmap;
        displayedBitmap = bitmap;
        imageReport = photoAnalyzer.analyze(bitmap);
        fruitPhotoConfirmed = false;
        enhancedPreview = false;
        screen = Screen.CHECK;
        checkStep = 0;
        showCheck();
        rebuildNavigation();
    }

    private void shareReport() {
        if (currentDiagnosis == null) return;
        StringBuilder report = new StringBuilder();
        report.append("ORCHARD CARE — FIELD CHECK\n");
        report.append("Date: ").append(new SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.getDefault()).format(new Date())).append("\n");
        report.append("Crop: ").append(SymptomGuideEngine.crop(currentDiagnosis.cropId).name).append("\n");
        report.append("Guide match: ").append(currentDiagnosis.primary == null ? "No close match" : currentDiagnosis.primary.name).append("\n");
        report.append("Attention: ").append(currentDiagnosis.severity).append("\n");
        report.append("Signs selected: ").append(currentDiagnosis.observedSigns).append("\n\n");
        report.append("This is a symptom-based educational guide. It is not an AI image diagnosis or a substitute for local expert advice.");
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Orchard Care field report");
        send.putExtra(Intent.EXTRA_TEXT, report.toString());
        startActivity(Intent.createChooser(send, "Share field report"));
    }

    private void openSource(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException exception) {
            Toast.makeText(this, "No browser is available to open the reference.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAbout() {
        new AlertDialog.Builder(this).setTitle("About Orchard Care")
                .setMessage("Orchard Care is a local, educational multi-fruit field guide. Photos are checked for basic quality and are not uploaded. The symptom guide uses transparent rules, not an AI image model. Confirm serious or uncertain problems with a local plant-health professional.")
                .setPositiveButton("Got it", null).show();
    }

    private LinearLayout statCard(String value, String caption) {
        LinearLayout stat = card();
        stat.addView(text(value, 23, GREEN, true));
        stat.addView(gap(3));
        stat.addView(text(caption, 11, MUTED, false));
        return stat;
    }

    private LinearLayout metric(String name, String value) {
        LinearLayout item = column();
        item.setPadding(dp(11), dp(8), dp(11), dp(8));
        item.setBackground(round(PAGE, 12, null, 0));
        item.addView(text(name, 10, MUTED, false));
        item.addView(gap(2));
        item.addView(text(value, 13, INK, true));
        return item;
    }

    private LinearLayout sectionTitle(String eyebrow, String title) {
        LinearLayout block = column();
        TextView small = text(eyebrow, 10, GREEN, true);
        small.setLetterSpacing(0.09f);
        block.addView(small);
        block.addView(gap(4));
        block.addView(text(title, 18, INK, true));
        return block;
    }

    private TextView pill(String label, int background, int foreground) {
        TextView view = text(label, 10, foreground, true);
        view.setLetterSpacing(0.03f);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), dp(7), dp(10), dp(7));
        view.setBackground(round(background, 20, null, 0));
        return view;
    }

    private TextView note(String content) {
        TextView note = text(content, 12, MUTED, false);
        note.setPadding(dp(13), dp(11), dp(13), dp(11));
        note.setBackground(round(Color.rgb(241, 243, 237), 14, null, 0));
        return note;
    }

    private void addBullets(LinearLayout parent, List<String> items) {
        for (String item : items) {
            LinearLayout line = row();
            TextView bullet = text("•", 16, GREEN, true);
            line.addView(bullet, new LinearLayout.LayoutParams(dp(19), ViewGroup.LayoutParams.WRAP_CONTENT));
            line.addView(text(item, 13, INK, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            line.setPadding(0, dp(5), 0, dp(4));
            parent.addView(line);
        }
    }

    private LinearLayout progressRow(int step) {
        LinearLayout row = new LinearLayout(this);
        String[] labels = {"PHOTO & FRUIT", "SYMPTOMS", "GUIDE"};
        for (int i = 0; i < labels.length; i++) {
            LinearLayout stepView = column();
            TextView bar = text(" ", 1, WHITE, false);
            bar.setBackground(round(i <= step ? GREEN : BORDER, 3, null, 0));
            stepView.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)));
            stepView.addView(gap(6));
            TextView label = text(labels[i], 9, i == step ? GREEN : MUTED, i == step);
            stepView.addView(label);
            row.addView(stepView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            if (i < 2) row.addView(gapHorizontal(8));
        }
        return row;
    }

    private TextView action(String label, int background, int foreground, boolean prominent, View.OnClickListener listener) {
        TextView button = text(label, 14, foreground, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(13), dp(14), dp(13), dp(14));
        button.setBackground(round(background, 15, prominent ? null : BORDER, prominent ? 0 : 1));
        button.setClickable(true);
        button.setOnClickListener(listener);
        return button;
    }

    private LinearLayout card() {
        LinearLayout card = column();
        card.setPadding(dp(15), dp(14), dp(15), dp(14));
        card.setBackground(round(WHITE, 19, BORDER, 1));
        return card;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private View gap(int height) {
        return new View(this) {{ setLayoutParams(new LinearLayout.LayoutParams(1, dp(height))); }};
    }

    private View gapHorizontal(int width) {
        return new View(this) {{ setLayoutParams(new LinearLayout.LayoutParams(dp(width), 1)); }};
    }

    private GradientDrawable round(int color, int radius, Integer strokeColor, int strokeWidth) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        if (strokeColor != null && strokeWidth > 0) shape.setStroke(dp(strokeWidth), strokeColor);
        return shape;
    }

    private GradientDrawable gradient(int start, int end, int radius) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override public void onBackPressed() {
        if (screen == Screen.CHECK && checkStep > 0) {
            checkStep = 0;
            showCheck();
            return;
        }
        if (screen == Screen.RESULT && openedRecord != null) {
            openedRecord = null;
            screen = Screen.HISTORY;
            showHistory();
            return;
        }
        if (screen != Screen.HOME) {
            openedRecord = null;
            screen = Screen.HOME;
            showHome();
            return;
        }
        super.onBackPressed();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (historyStore != null) historyStore.close();
        if (originalBitmap != null && !originalBitmap.isRecycled()) originalBitmap.recycle();
        if (displayedBitmap != null && displayedBitmap != originalBitmap && !displayedBitmap.isRecycled()) displayedBitmap.recycle();
    }
}
