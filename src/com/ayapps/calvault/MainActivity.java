package com.ayapps.calvault;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.content.res.ColorStateList;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.InputType;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.security.MessageDigest;

public class MainActivity extends Activity {
  private TextView screen;
  private String expr = "";
  private boolean inVault, picking;

  @Override public void onCreate(Bundle b) { super.onCreate(b);
    getWindow().setBackgroundDrawable(new ColorDrawable(0xFF0B0E17));
    getWindow().setStatusBarColor(0xFF0B0E17);
    getWindow().setNavigationBarColor(0xFF0B0E17);
    calculator();
    findViewById(android.R.id.content).setForeground(rainbowBorder());
  }
  private Drawable rainbowBorder() {
    return new Drawable() {
      private final android.graphics.Paint p = new android.graphics.Paint(1);
      @Override public void draw(android.graphics.Canvas c) {
        float half = dp(5) / 2f, w = getBounds().width(), h = getBounds().height();
        p.setStyle(android.graphics.Paint.Style.STROKE); p.setStrokeWidth(dp(5));
        p.setShader(new android.graphics.LinearGradient(0, 0, w, h,
            new int[]{0xFFFF0000, 0xFFFF8C00, 0xFFFFE600, 0xFF00D26A, 0xFF00B7FF, 0xFF4C5BFF, 0xFFB845FF},
            null, android.graphics.Shader.TileMode.CLAMP));
        c.drawRoundRect(half, half, w - half, h - half, dp(18), dp(18), p);
      }
      @Override public void setAlpha(int a) {}
      @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
      @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    };
  }
  private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

  private void calculator() {
    inVault = false; expr = "";
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    LinearLayout root = column();
    root.setPadding(dp(8), dp(8), dp(8), dp(8));
    root.setBackground(mathBackground());
    screen = new TextView(this);
    screen.setTextColor(0xFFFFFFFF); screen.setMaxLines(2);
    screen.setPadding(dp(16), dp(16), dp(16), dp(16));
    screen.setAutoSizeTextTypeUniformWithConfiguration(20, 56, 2, android.util.TypedValue.COMPLEX_UNIT_SP);
    screen.setGravity(Gravity.END | Gravity.BOTTOM);
    screen.setText("0");
    root.addView(screen, new LinearLayout.LayoutParams(-1, 0, 2));
    String[][] keys = {
      {"sin(", "cos(", "tan(", "ln(", "log("},
      {"√(", "^", "!", "π", "e"},
      {"(", ")", "%", "⌫", "C"},
      {"7", "8", "9", "÷"}, {"4", "5", "6", "×"},
      {"1", "2", "3", "-"}, {"0", ".", "=", "+"}};
    for (String[] line : keys) {
      LinearLayout row = new LinearLayout(this);
      for (String k : line) {
        Button btn = button(k, v -> { rise(v, k); press(k); });
        btn.setPadding(0, 0, 0, 0); btn.setMinHeight(0); btn.setMinimumHeight(0);
        if (k.equals("=")) btn.setOnLongClickListener(v -> { setPin(); return true; });
        row.addView(btn, new LinearLayout.LayoutParams(0, -1, 1));
      }
      root.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
    }
    setContentView(root);
  }

  private void press(String k) {
    if (k.equals("C")) expr = "";
    else if (k.equals("⌫")) { if (!expr.isEmpty()) expr = expr.substring(0, expr.length() - 1); }
    else if (k.equals("=")) {
      String saved = prefs().getString("pin", null);
      if (saved != null && saved.equals(hash(expr))) { vault(); return; }
      try {
        double v = Math2.eval(expr);
        if (Double.isNaN(v) || Double.isInfinite(v)) throw new RuntimeException();
        expr = new java.math.BigDecimal(v).round(new java.math.MathContext(12))
            .stripTrailingZeros().toPlainString();
      } catch (Exception e) { screen.setText("Kosa"); expr = ""; return; }
    } else expr += k;
    screen.setText(expr.isEmpty() ? "0" : expr);
  }

  private Drawable mathBackground() {
    return new Drawable() {
      private final android.graphics.Paint p = new android.graphics.Paint(1);
      @Override public void draw(android.graphics.Canvas c) {
        int w = getBounds().width(), h = getBounds().height();
        c.drawColor(0xFF0B0E17);
        String[] f = {"π", "√x", "∑", "∫dx", "e=mc²", "a²+b²=c²", "sin θ", "log n",
            "3.14", "Δ", "f(x)", "∞", "42", "cos x", "x²", "÷"};
        p.setTextSize(dp(17)); p.setColor(0x665C7CFA);
        int k = 0;
        for (int y = dp(30); y < h; y += dp(52))
          for (int x = (y / dp(52) % 2) * dp(40); x < w; x += dp(105)) c.drawText(f[k++ % f.length], x, y, p);
        p.setTextAlign(android.graphics.Paint.Align.CENTER);
        p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD); p.setFakeBoldText(true);
        p.setTextSize(w * 0.68f); p.setColor(0x8000E5FF);
        c.drawText("AY", w / 2f, h / 2f - (p.ascent() + p.descent()) / 2, p);
        p.setTypeface(android.graphics.Typeface.DEFAULT);
        p.setTextAlign(android.graphics.Paint.Align.LEFT); p.setFakeBoldText(false);
      }
      @Override public void setAlpha(int a) {}
      @Override public void setColorFilter(android.graphics.ColorFilter cf) {}
      @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    };
  }

  private void rise(View key, String text) {
    FrameLayout layer = findViewById(android.R.id.content);
    int[] a = new int[2], b = new int[2];
    key.getLocationInWindow(a); layer.getLocationInWindow(b);
    TextView t = new TextView(this);
    t.setText(text); t.setTextSize(30); t.setGravity(Gravity.CENTER);
    t.setTextColor(0xFF7DF9FF); t.setShadowLayer(24, 0, 0, 0xFF00E5FF);
    layer.addView(t, new FrameLayout.LayoutParams(key.getWidth(), key.getHeight()));
    t.setX(a[0] - b[0]); t.setY(a[1] - b[1]);
    t.animate().translationYBy(-dp(120)).alpha(0).scaleX(1.6f).scaleY(1.6f)
        .setDuration(600).withEndAction(() -> layer.removeView(t)).start();
  }

  private void setPin() {
    if (prefs().contains("pin")) return;
    if (!expr.matches("\\d{4,}")) { say("Andika PIN ya namba 4+ kisha shikilia ="); return; }
    prefs().edit().putString("pin", hash(expr)).apply();
    say("PIN imehifadhiwa"); press("C");
  }

  private SharedPreferences prefs() { return getSharedPreferences("p", 0); }

  private String hash(String t) {
    try {
      byte[] d = MessageDigest.getInstance("SHA-256").digest(t.getBytes("UTF-8"));
      return android.util.Base64.encodeToString(d, android.util.Base64.NO_WRAP);
    } catch (Exception e) { throw new RuntimeException(e); }
  }

  private File dir() { File d = new File(getFilesDir(), "vault"); d.mkdirs(); return d; }

  private void vault() {
    inVault = true;
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    LinearLayout root = column();
    root.setPadding(dp(8), dp(8), dp(8), dp(8));
    root.addView(button("+ Ficha faili", v -> {
      Intent in = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
          .addCategory(Intent.CATEGORY_OPENABLE);
      picking = true; startActivityForResult(in, 1);
    }));
    root.addView(button("Badili PIN", v -> changePin()));
    root.addView(button("Funga", v -> calculator()));
    TextView title = new TextView(this);
    title.setText("Faili zangu (" + dir().listFiles().length + ")");
    title.setTextSize(22); title.setTextColor(0xFFFFFFFF);
    title.setPadding(dp(8), dp(16), dp(8), dp(12));
    Drawable lock = getApplicationInfo().loadIcon(getPackageManager());
    lock.setBounds(0, 0, dp(32), dp(32));
    title.setCompoundDrawables(lock, null, null, null);
    title.setCompoundDrawablePadding(dp(10));
    title.setGravity(Gravity.CENTER_VERTICAL);
    root.addView(title);
    LinearLayout list = column();
    for (File f : dir().listFiles()) list.addView(button(f.getName(), v -> options(f)));
    ScrollView sv = new ScrollView(this); sv.addView(list);
    root.addView(sv);
    setContentView(root);
  }

  private void options(File f) {
    new AlertDialog.Builder(this).setTitle(f.getName())
      .setPositiveButton("Toa nje", (d, w) -> export(f))
      .setNegativeButton("Futa", (d, w) -> confirm("Futa kabisa?", () -> { f.delete(); vault(); }))
      .setNeutralButton("Ghairi", null).show();
  }

  private void export(File f) {
    say("Inatoa...");
    new Thread(() -> {
      Uri uri = null;
      try {
        String n = f.getName();
        String ext = n.substring(n.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT);
        String type = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, n);
        v.put(MediaStore.MediaColumns.MIME_TYPE, type == null ? "application/octet-stream" : type);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/Imetolewa");
        uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        try (InputStream in = new FileInputStream(f);
             OutputStream out = getContentResolver().openOutputStream(uri)) { copy(in, out); }
        f.delete();
        runOnUiThread(() -> {
          say("Imetolewa: Downloads/Imetolewa");
          if (inVault) vault();
        });
      } catch (Exception e) {
        if (uri != null) getContentResolver().delete(uri, null, null);
        runOnUiThread(() -> say("Imeshindikana: " + e.getMessage()));
      }
    }).start();
  }

  private EditText pinField(String hint) {
    EditText t = new EditText(this); t.setHint(hint);
    t.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    return t;
  }

  private void changePin() {
    EditText a = pinField("PIN mpya (namba 4+)"), b = pinField("Rudia PIN mpya");
    LinearLayout box = column(); box.addView(a); box.addView(b);
    new AlertDialog.Builder(this).setTitle("Badili PIN").setView(box)
      .setPositiveButton("Hifadhi", (d, w) -> {
        String p = a.getText().toString();
        if (!p.matches("\\d{4,}") || !p.equals(b.getText().toString())) {
          say("PIN haijabadilika: hazilingani au ni fupi"); return;
        }
        prefs().edit().putString("pin", hash(p)).apply();
        say("PIN imebadilishwa");
      }).setNegativeButton("Ghairi", null).show();
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    picking = false;
    if (res != RESULT_OK || data == null) return;
    Uri uri = data.getData();
    if (req != 1) return;
    File target = unique(name(uri));
    say("Inanakili...");
    new Thread(() -> {
      try {
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(target)) { copy(in, out); }
        runOnUiThread(() -> {
          say("Imekamilika");
          if (!inVault) return;
          vault();
          confirm("Futa faili la asili?", () -> {
            try { DocumentsContract.deleteDocument(getContentResolver(), uri); }
            catch (Exception e) { say("Imeshindikana, lifute mwenyewe"); }
          });
        });
      } catch (Exception e) {
        target.delete();
        runOnUiThread(() -> say("Imeshindikana"));
      }
    }).start();
  }

  private void copy(InputStream in, OutputStream out) throws IOException {
    byte[] buf = new byte[65536]; int n;
    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
  }

  private String name(Uri uri) {
    try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
      if (c != null && c.moveToFirst())
        return c.getString(c.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)).replace('/', '_');
    }
    return "faili";
  }

  private File unique(String n) {
    File f = new File(dir(), n);
    for (int k = 1; f.exists(); k++) f = new File(dir(), k + "_" + n);
    return f;
  }

  private void confirm(String q, Runnable yes) {
    new AlertDialog.Builder(this).setMessage(q)
      .setPositiveButton("Ndiyo", (d, w) -> yes.run()).setNegativeButton("Hapana", null).show();
  }
  private LinearLayout column() {
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
  }
  private Button button(String t, View.OnClickListener c) {
    Button b = new Button(this); b.setText(t); b.setOnClickListener(c);
    int bg = 0xFF252A36, fg = 0xFFFFFFFF;
    if (t.matches("[0-9.]")) bg = 0xFF252A36;
    else if (t.equals("=")) bg = 0xFF12B886;
    else if (t.matches("[÷×+\\-]")) bg = 0xFFF08C00;
    else if (t.equals("C") || t.equals("⌫")) bg = 0xFFC92A2A;
    else if (t.equals("Funga")) bg = 0xFF495057;
    else if (t.equals("+ Ficha faili")) bg = 0xFF12B886;
    else if (t.equals("Badili PIN")) bg = 0xFF4C6EF5;
    else if (!inVault) { bg = 0xFF171C2B; fg = 0xFF91A7FF; }
    if (!inVault) bg = (bg & 0x00FFFFFF) | 0x99000000;
    GradientDrawable shape = new GradientDrawable();
    shape.setColor(bg); shape.setCornerRadius(dp(18));
    GradientDrawable halo = new GradientDrawable();
    halo.setColor(bg); halo.setCornerRadius(dp(20)); halo.setStroke(dp(6), 0x6600E5FF);
    GradientDrawable edge = new GradientDrawable();
    edge.setColor(0x22FFFFFF); edge.setCornerRadius(dp(16)); edge.setStroke(dp(2), 0xFF7DF9FF);
    StateListDrawable states = new StateListDrawable();
    states.addState(new int[]{android.R.attr.state_pressed},
        new LayerDrawable(new Drawable[]{halo, new InsetDrawable(edge, dp(3))}));
    states.addState(new int[]{}, shape);
    states.setExitFadeDuration(350);
    b.setBackground(new InsetDrawable(states, dp(4)));
    b.setStateListAnimator(null);
    b.setTextColor(fg); b.setTextSize(t.matches("[0-9.=÷×+\\-]") ? 24 : 16);
    b.setAllCaps(false); b.setMinHeight(dp(56));
    return b;
  }
  private void say(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

  @Override protected void onStop() { super.onStop(); if (inVault && !picking) calculator(); }
  @Override public void onBackPressed() { if (inVault) calculator(); else super.onBackPressed(); }
}
