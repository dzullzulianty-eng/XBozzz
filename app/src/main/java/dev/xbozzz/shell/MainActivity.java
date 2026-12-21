package dev.xbozzz.shell;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(9, 14, 24);
    private static final int PANEL = Color.rgb(15, 23, 38);
    private static final int GREEN = Color.rgb(72, 229, 163);
    private static final int TEXT = Color.rgb(224, 232, 244);
    private static final int MUTED = Color.rgb(139, 154, 176);
    private static final int MAX_OUTPUT = 24000;

    private final ExecutorService commandExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService readerExecutor = Executors.newCachedThreadPool();
    private final List<String> history = new ArrayList<>();

    private TextView terminalOutput;
    private TextView pathLabel;
    private EditText commandInput;
    private Button runButton;
    private ScrollView scrollView;
    private File homeDirectory;
    private File workingDirectory;
    private volatile Process activeProcess;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        homeDirectory = getFilesDir();
        workingDirectory = homeDirectory;
        buildInterface();

        appendLine("XBozzz Shell 0.1.0");
        appendLine("Android local shell - no root required");
        appendLine("Type help to see starter commands.");
        appendLine("This stage uses Android system utilities, not a full Linux distribution.");
        appendLine("");
        updatePathLabel();
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("XBozzz Shell");
        title.setTextColor(TEXT);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        TextView subtitle = new TextView(this);
        subtitle.setText("ANDROID TERMINAL WORKSPACE");
        subtitle.setTextColor(MUTED);
        subtitle.setTextSize(10);
        subtitle.setLetterSpacing(0.08f);
        brand.addView(title);
        brand.addView(subtitle);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));

        Button clearButton = makeButton("CLEAR", PANEL, TEXT);
        clearButton.setOnClickListener(v -> terminalOutput.setText(""));
        header.addView(clearButton, new LinearLayout.LayoutParams(-2, dp(40)));

        Button stopButton = makeButton("STOP", Color.rgb(80, 35, 45), Color.rgb(255, 190, 190));
        stopButton.setOnClickListener(v -> {
            Process process = activeProcess;
            if (process != null) {
                process.destroyForcibly();
                appendLine("[stop requested]");
            }
        });
        LinearLayout.LayoutParams stopParams = new LinearLayout.LayoutParams(-2, dp(40));
        stopParams.leftMargin = dp(8);
        header.addView(stopButton, stopParams);
        root.addView(header);

        pathLabel = new TextView(this);
        pathLabel.setTextColor(GREEN);
        pathLabel.setTextSize(12);
        pathLabel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        pathLabel.setPadding(dp(2), dp(12), dp(2), dp(10));
        root.addView(pathLabel);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setBackground(roundRect(PANEL, 14));
        scrollView.setPadding(dp(12), dp(12), dp(12), dp(12));

        terminalOutput = new TextView(this);
        terminalOutput.setTextColor(TEXT);
        terminalOutput.setTextSize(13);
        terminalOutput.setTypeface(Typeface.MONOSPACE);
        terminalOutput.setTextIsSelectable(true);
        terminalOutput.setLineSpacing(dp(2), 1.0f);
        scrollView.addView(terminalOutput, new ScrollView.LayoutParams(-1, -2));

        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        root.addView(scrollView, scrollParams);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setPadding(0, dp(12), 0, 0);

        commandInput = new EditText(this);
        commandInput.setSingleLine(true);
        commandInput.setTextColor(TEXT);
        commandInput.setHintTextColor(MUTED);
        commandInput.setHint("Enter a command...");
        commandInput.setTextSize(14);
        commandInput.setPadding(dp(14), 0, dp(12), 0);
        commandInput.setImeOptions(EditorInfo.IME_ACTION_GO);
        commandInput.setBackground(roundRect(Color.rgb(22, 32, 49), 12));
        inputRow.addView(commandInput, new LinearLayout.LayoutParams(0, dp(50), 1));

        runButton = makeButton("RUN", GREEN, Color.rgb(7, 24, 19));
        runButton.setOnClickListener(v -> executeCommand());
        LinearLayout.LayoutParams runParams = new LinearLayout.LayoutParams(dp(76), dp(50));
        runParams.leftMargin = dp(8);
        inputRow.addView(runButton, runParams);

        commandInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                executeCommand();
                return true;
            }
            return false;
        });

        root.addView(inputRow);
        setContentView(root);
    }

    private void executeCommand() {
        String command = commandInput.getText().toString().trim();
        if (command.isEmpty()) return;
        commandInput.setText("");
        history.add(command);

        if ("clear".equals(command)) {
            terminalOutput.setText("");
            return;
        }
        if ("help".equals(command)) {
            appendLine(prompt() + command);
            appendLine("Starter commands: pwd, ls, cd, whoami, id, uname, getprop, df, ps, toybox");
            appendLine("Use Android shell commands available to this app.");
            appendLine("This version does not yet include apt/pkg, proot, Python or a PTY terminal.");
            return;
        }
        if ("history".equals(command)) {
            appendLine(prompt() + command);
            for (int i = 0; i < history.size(); i++) {
                appendLine((i + 1) + "  " + history.get(i));
            }
            return;
        }
        if ("cd".equals(command) || command.startsWith("cd ")) {
            changeDirectory(command.length() > 2 ? command.substring(2).trim() : "");
            return;
        }

        appendLine(prompt() + command);
        runButton.setEnabled(false);
        commandInput.setEnabled(false);

        commandExecutor.execute(() -> {
            String result = "";
            String status = "";
            try {
                ProcessBuilder builder = new ProcessBuilder("/system/bin/sh", "-c", command);
                builder.directory(workingDirectory);
                builder.redirectErrorStream(true);
                builder.environment().put("HOME", homeDirectory.getAbsolutePath());
                builder.environment().put("TMPDIR", getCacheDir().getAbsolutePath());
                builder.environment().put("PATH", "/system/bin:/system/xbin");

                Process process = builder.start();
                activeProcess = process;

                Future<String> outputFuture = readerExecutor.submit(() -> readOutput(process));
                boolean finished = process.waitFor(25, TimeUnit.SECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    status = "[command stopped after 25 seconds]";
                } else {
                    status = "[exit " + process.exitValue() + "]";
                }
                result = outputFuture.get(3, TimeUnit.SECONDS);
            } catch (Exception e) {
                result = "Execution error: " + e.getClass().getSimpleName() + ": " + e.getMessage();
            } finally {
                activeProcess = null;
            }

            final String finalResult = result;
            final String finalStatus = status;
            runOnUiThread(() -> {
                if (!finalResult.isEmpty()) appendLine(finalResult);
                if (!finalStatus.isEmpty()) appendLine(finalStatus);
                runButton.setEnabled(true);
                commandInput.setEnabled(true);
                commandInput.requestFocus();
            });
        });
    }

    private String readOutput(Process process) throws Exception {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (builder.length() < MAX_OUTPUT) {
                    builder.append(line).append('\n');
                } else {
                    builder.append("[output truncated]").append('\n');
                    break;
                }
            }
        }
        return builder.toString().trim();
    }

    private void changeDirectory(String requestedPath) {
        String path = requestedPath;
        if (path.isEmpty() || "~".equals(path)) {
            path = homeDirectory.getAbsolutePath();
        }
        File candidate = path.startsWith("/")
                ? new File(path)
                : new File(workingDirectory, path);

        try {
            File canonicalHome = homeDirectory.getCanonicalFile();
            File canonicalTarget = candidate.getCanonicalFile();
            String homePath = canonicalHome.getPath();
            String targetPath = canonicalTarget.getPath();
            if (!targetPath.equals(homePath) && !targetPath.startsWith(homePath + File.separator)) {
                appendLine("cd: access is limited to the app's private workspace.");
                return;
            }
            if (!canonicalTarget.isDirectory()) {
                appendLine("cd: not a directory: " + requestedPath);
                return;
            }
            workingDirectory = canonicalTarget;
            appendLine(prompt());
            updatePathLabel();
        } catch (Exception e) {
            appendLine("cd: " + e.getMessage());
        }
    }

    private String prompt() {
        String relative = workingDirectory.getAbsolutePath();
        String home = homeDirectory.getAbsolutePath();
        if (relative.equals(home)) relative = "~";
        else if (relative.startsWith(home + File.separator)) relative = "~" + relative.substring(home.length());
        return "xbozzz:" + relative + "$ ";
    }

    private void updatePathLabel() {
        pathLabel.setText("WORKSPACE  " + prompt());
    }

    private void appendLine(String value) {
        runOnUiThread(() -> {
            String current = terminalOutput.getText().toString();
            if (current.length() > MAX_OUTPUT) {
                terminalOutput.setText(current.substring(current.length() / 2));
            }
            terminalOutput.append(value + "\n");
            scrollView.post(() -> scrollView.fullScroll(View.FOCUS_DOWN));
        });
    }

    private Button makeButton(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(11);
        button.setAllCaps(false);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(foreground);
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setBackground(roundRect(background, 10));
        return button;
    }

    private GradientDrawable roundRect(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        Process process = activeProcess;
        if (process != null) process.destroyForcibly();
        commandExecutor.shutdownNow();
        readerExecutor.shutdownNow();
        super.onDestroy();
    }
}
