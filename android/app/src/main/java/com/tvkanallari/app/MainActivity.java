package com.tvkanallari.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int IMPORT = 100, EXPORT_JSON = 101, EXPORT_CSV = 102;
    private static final int TEXT_PRIMARY = Color.rgb(241, 245, 249);
    private static final int TEXT_SECONDARY = Color.rgb(148, 168, 198);
    private static final int TEXT_MUTED = Color.rgb(104, 130, 166);
    private static final int ACCENT_CYAN = Color.rgb(56, 189, 248);
    private static final int ACCENT_SKY = Color.rgb(125, 211, 252);
    private static final int BADGE_UHD_TEXT = Color.rgb(252, 211, 77);
    private static final int BADGE_HD_TEXT = Color.rgb(125, 211, 252);
    private static final int BADGE_LOCKED_TEXT = Color.rgb(253, 164, 175);
    private static final int BADGE_MOVED_TEXT = Color.rgb(110, 231, 183);

    private final ChannelEditor editor = new ChannelEditor();
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final List<RowItem> visible = new ArrayList<>();
    private final List<Button> actionButtons = new ArrayList<>();
    private DocumentStore store;
    private TextView summary, status, emptyTitle, emptySubtitle, offlineBadge;
    private EditText search;
    private ListView list;
    private LinearLayout actions;
    private Button firstActionButton, undoButton, redoButton;
    private ChannelAdapter adapter;
    private boolean loading;
    private String pendingExport;

    private static final class RowItem {
        final Channel channel;
        final int position;
        final boolean moved;
        RowItem(Channel channel, int position, boolean moved) {
            this.channel = channel;
            this.position = position;
            this.moved = moved;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store = new DocumentStore(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(44), dp(22), dp(44), dp(18));
        root.setBackgroundResource(R.drawable.bg_screen);

        // Top studio header bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, dp(14));

        ImageView brandIcon = new ImageView(this);
        brandIcon.setImageResource(R.drawable.app_icon);
        brandIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(42), dp(42));
        iconLp.setMarginEnd(dp(14));
        header.addView(brandIcon, iconLp);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title = label(getString(R.string.app_name), 23, TEXT_PRIMARY, true);
        title.setLetterSpacing(-0.01f);
        titleBox.addView(title);

        summary = label(getString(R.string.intro), 13.5f, TEXT_SECONDARY, false);
        summary.setSingleLine(true);
        summary.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams sumLp = new LinearLayout.LayoutParams(-2, -2);
        sumLp.topMargin = dp(2);
        titleBox.addView(summary, sumLp);
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

        offlineBadge = pill(getString(R.string.badge_offline), R.drawable.bg_header_pill, ACCENT_SKY, 11.5f);
        offlineBadge.setPadding(dp(14), dp(6), dp(14), dp(6));
        header.addView(offlineBadge);
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // Main two-column TV workspace
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        // Left stage panel (search + channel cards)
        LinearLayout stagePanel = new LinearLayout(this);
        stagePanel.setOrientation(LinearLayout.VERTICAL);
        stagePanel.setBackgroundResource(R.drawable.bg_panel);
        stagePanel.setPadding(dp(18), dp(16), dp(18), dp(14));
        content.addView(stagePanel, new LinearLayout.LayoutParams(0, -1, 1));

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(TEXT_PRIMARY);
        search.setHintTextColor(TEXT_MUTED);
        search.setHint(R.string.search);
        search.setContentDescription(getString(R.string.search));
        search.setBackgroundResource(R.drawable.bg_search);
        search.setPadding(dp(16), 0, dp(16), 0);
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(-1, dp(46));
        searchLp.bottomMargin = dp(12);
        stagePanel.addView(search, searchLp);

        list = new ListView(this);
        int listId = View.generateViewId();
        list.setId(listId);
        list.setDivider(null);
        list.setDividerHeight(dp(8));
        list.setSelector(R.drawable.focus_ring);
        list.setDrawSelectorOnTop(true);
        list.setItemsCanFocus(false);
        list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        list.setVerticalScrollBarEnabled(false);
        list.setClipToPadding(false);
        list.setPadding(0, dp(2), 0, dp(8));

        LinearLayout emptyBox = new LinearLayout(this);
        emptyBox.setOrientation(LinearLayout.VERTICAL);
        emptyBox.setGravity(Gravity.CENTER);
        emptyBox.setPadding(dp(32), dp(24), dp(32), dp(24));
        ImageView emptyIcon = new ImageView(this);
        emptyIcon.setImageResource(R.drawable.app_icon);
        emptyIcon.setAlpha(0.85f);
        emptyIcon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams emptyIconLp = new LinearLayout.LayoutParams(dp(64), dp(64));
        emptyIconLp.bottomMargin = dp(14);
        emptyBox.addView(emptyIcon, emptyIconLp);
        emptyTitle = label(getString(R.string.empty_title), 19, TEXT_PRIMARY, true);
        emptyTitle.setGravity(Gravity.CENTER);
        emptyBox.addView(emptyTitle);
        emptySubtitle = label(getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.empty_list : R.string.empty_list_offline), 14.5f, TEXT_SECONDARY, false);
        emptySubtitle.setGravity(Gravity.CENTER);
        emptySubtitle.setLineSpacing(dp(4), 1f);
        LinearLayout.LayoutParams emptySubLp = new LinearLayout.LayoutParams(-2, -2);
        emptySubLp.topMargin = dp(8);
        emptyBox.addView(emptySubtitle, emptySubLp);
        stagePanel.addView(emptyBox, new LinearLayout.LayoutParams(-1, 0, 1));
        list.setEmptyView(emptyBox);
        stagePanel.addView(list, new LinearLayout.LayoutParams(-1, 0, 1));

        adapter = new ChannelAdapter();
        list.setAdapter(adapter);

        // Right remote action dock
        ScrollView dockScroll = new ScrollView(this);
        dockScroll.setFillViewport(false);
        dockScroll.setVerticalScrollBarEnabled(false);
        dockScroll.setBackgroundResource(R.drawable.bg_panel);
        dockScroll.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(dp(278), -1);
        dockLp.setMarginStart(dp(18));
        content.addView(dockScroll, dockLp);

        actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setClipChildren(false);
        actions.setClipToPadding(false);
        dockScroll.addView(actions);

        addSection(R.string.section_source, true);
        if (BuildConfig.TV_ACCESSIBILITY_ENABLED) {
            firstActionButton = addAction(R.string.read_tv, this::readTv, R.drawable.bg_action_primary, true, listId);
            addAction(R.string.import_file, this::importFile, R.drawable.bg_action_button, false, listId);
        } else {
            firstActionButton = addAction(R.string.import_file, this::importFile, R.drawable.bg_action_primary, true, listId);
        }
        int firstActionId = View.generateViewId();
        firstActionButton.setId(firstActionId);
        list.setNextFocusRightId(firstActionId);
        search.setNextFocusRightId(firstActionId);

        addAction(R.string.sample, this::loadSample, R.drawable.bg_action_button, false, listId);

        addSection(R.string.section_organize, false);
        addAction(R.string.sort_hd, () -> edit(() -> editor.sort(true, Locale.getDefault())), R.drawable.bg_action_button, false, listId);
        addAction(R.string.sort_az, () -> edit(() -> editor.sort(false, Locale.getDefault())), R.drawable.bg_action_button, false, listId);
        undoButton = addAction(R.string.undo, () -> edit(editor::undo), R.drawable.bg_action_subtle, false, listId);
        redoButton = addAction(R.string.redo, () -> edit(editor::redo), R.drawable.bg_action_subtle, false, listId);
        addAction(R.string.reset_order, () -> confirm(getString(R.string.reset_question), () -> edit(editor::reset)), R.drawable.bg_action_subtle, false, listId);

        addSection(R.string.section_export, false);
        addAction(R.string.export_json, () -> exportFile(false), R.drawable.bg_action_button, false, listId);
        addAction(R.string.export_csv, () -> exportFile(true), R.drawable.bg_action_button, false, listId);
        addAction(R.string.restore_backup, this::restore, R.drawable.bg_action_subtle, false, listId);

        if (BuildConfig.TV_WRITE_ENABLED) {
            addSection(R.string.section_experimental, false);
            addAction(R.string.test_move, () -> applyToTv(1), R.drawable.bg_action_button, false, listId);
            addAction(R.string.apply_order, () -> applyToTv(0), R.drawable.bg_action_button, false, listId);
        }

        addSection(R.string.section_system, false);
        if (BuildConfig.TV_ACCESSIBILITY_ENABLED) {
            addAction(R.string.stop, () -> {
                TvAccessibilityService service = TvAccessibilityService.active();
                if (service != null) service.stop();
                showStatus(store.lastOperation());
            }, R.drawable.bg_action_subtle, false, listId);
        }
        addAction(R.string.compatibility, this::compatibility, R.drawable.bg_action_subtle, false, listId);
        addAction(R.string.privacy, () -> message(getString(R.string.privacy),
            getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.privacy_content : R.string.privacy_content_release)), R.drawable.bg_action_subtle, false, listId);

        // Bottom telemetry and remote hint bar
        LinearLayout statusBar = new LinearLayout(this);
        statusBar.setOrientation(LinearLayout.HORIZONTAL);
        statusBar.setGravity(Gravity.CENTER_VERTICAL);
        statusBar.setBackgroundResource(R.drawable.bg_status_bar);
        statusBar.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams statusBarLp = new LinearLayout.LayoutParams(-1, -2);
        statusBarLp.topMargin = dp(12);

        View dot = new View(this);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(ACCENT_CYAN);
        dot.setBackground(dotBg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(8), dp(8));
        dotLp.setMarginEnd(dp(10));
        statusBar.addView(dot, dotLp);

        status = label(getString(R.string.intro), 12.5f, TEXT_PRIMARY, false);
        status.setSingleLine(true);
        status.setEllipsize(TextUtils.TruncateAt.END);
        statusBar.addView(status, new LinearLayout.LayoutParams(0, -2, 1));

        TextView hints = label(getString(R.string.remote_hints), 12f, TEXT_MUTED, false);
        hints.setSingleLine(true);
        LinearLayout.LayoutParams hintsLp = new LinearLayout.LayoutParams(-2, -2);
        hintsLp.setMarginStart(dp(16));
        statusBar.addView(hints, hintsLp);
        root.addView(statusBar, statusBarLp);

        setContentView(root);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { render(); }
            public void afterTextChanged(Editable s) {}
        });
        list.setOnItemClickListener((parent, view, position, id) -> channelActions(visible.get(position).channel));
        firstActionButton.requestFocus();
    }

    @Override protected void onResume() { super.onResume(); reload(); }
    @Override protected void onDestroy() { io.shutdown(); super.onDestroy(); }

    private void reload() {
        loading = true; enableActions(false);
        io.execute(() -> {
            try {
                ChannelDocument doc = store.load();
                String operation = store.lastOperation();
                runOnUiThread(() -> {
                    if (isDestroyed()) return;
                    editor.load(doc); loading = false; enableActions(true); render(); showStatus(operation);
                });
            } catch (Exception e) {
                runOnUiThread(() -> { loading = false; enableActions(true); error(e); });
            }
        });
    }

    private void render() {
        if (list == null) return;
        int selectedAt = list.getSelectedItemPosition();
        long selectedId = selectedAt >= 0 && selectedAt < visible.size() ? visible.get(selectedAt).channel.id : -1;
        visible.clear();
        ChannelDocument doc = editor.document();
        String query = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        if (doc != null) {
            HashMap<Long, Integer> baselineIndex = new HashMap<>();
            List<Channel> base = doc.baseline();
            for (int i = 0; i < base.size(); i++) baselineIndex.put(base.get(i).id, i);
            for (int i = 0; i < doc.channels.size(); i++) {
                Channel channel = doc.channels.get(i);
                if (!query.isEmpty() && !channel.name.toLowerCase(Locale.getDefault()).contains(query)
                    && !String.valueOf(i + 1).equals(query)
                    && (channel.number == null || !String.valueOf(channel.number).equals(query))) continue;
                Integer origPos = baselineIndex.get(channel.id);
                boolean moved = origPos != null && origPos != i;
                visible.add(new RowItem(channel, i + 1, moved));
            }
            summary.setText(getString(R.string.list_summary, doc.channels.size(), doc.device));
            emptyTitle.setText(R.string.no_matches);
            emptySubtitle.setText(query.isEmpty() ? getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.empty_list : R.string.empty_list_offline) : "");
        } else {
            summary.setText(R.string.intro);
            emptyTitle.setText(R.string.empty_title);
            emptySubtitle.setText(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.empty_list : R.string.empty_list_offline);
        }
        adapter.notifyDataSetChanged();
        if (undoButton != null) undoButton.setAlpha(editor.canUndo() ? 1f : 0.45f);
        if (redoButton != null) redoButton.setAlpha(editor.canRedo() ? 1f : 0.45f);
        if (list.hasFocus()) {
            for (int i = 0; i < visible.size(); i++) {
                if (visible.get(i).channel.id == selectedId) { list.setSelection(i); break; }
            }
        }
    }

    private final class ChannelAdapter extends BaseAdapter {
        @Override public int getCount() { return visible.size(); }
        @Override public RowItem getItem(int position) { return visible.get(position); }
        @Override public long getItemId(int position) { return visible.get(position).channel.id; }

        @Override public View getView(int position, View convertView, ViewGroup parent) {
            RowHolder holder;
            if (convertView == null) {
                LinearLayout card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(R.drawable.bg_channel_card);
                card.setPadding(dp(14), dp(12), dp(16), dp(12));
                card.setMinimumHeight(dp(68));

                TextView indexBadge = label("", 14.5f, ACCENT_SKY, true);
                indexBadge.setGravity(Gravity.CENTER);
                indexBadge.setBackgroundResource(R.drawable.bg_badge_index);
                indexBadge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                LinearLayout.LayoutParams idxLp = new LinearLayout.LayoutParams(dp(54), dp(36));
                idxLp.setMarginEnd(dp(14));
                card.addView(indexBadge, idxLp);

                LinearLayout info = new LinearLayout(MainActivity.this);
                info.setOrientation(LinearLayout.VERTICAL);
                TextView name = label("", 17f, TEXT_PRIMARY, true);
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                info.addView(name);
                TextView meta = label("", 12.5f, TEXT_SECONDARY, false);
                meta.setSingleLine(true);
                LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(-2, -2);
                metaLp.topMargin = dp(2);
                info.addView(meta, metaLp);
                card.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

                LinearLayout badges = new LinearLayout(MainActivity.this);
                badges.setOrientation(LinearLayout.HORIZONTAL);
                badges.setGravity(Gravity.CENTER_VERTICAL);

                TextView movedBadge = pill(getString(R.string.badge_moved), R.drawable.bg_badge_moved, BADGE_MOVED_TEXT, 10.5f);
                TextView uhdBadge = pill("4K UHD", R.drawable.bg_badge_uhd, BADGE_UHD_TEXT, 10.5f);
                TextView hdBadge = pill("HD", R.drawable.bg_badge_hd, BADGE_HD_TEXT, 10.5f);
                TextView lockBadge = pill(getString(R.string.encrypted).toUpperCase(Locale.getDefault()), R.drawable.bg_badge_locked, BADGE_LOCKED_TEXT, 10.5f);
                for (TextView b : new TextView[]{movedBadge, uhdBadge, hdBadge, lockBadge}) {
                    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2);
                    bp.setMarginStart(dp(8));
                    badges.addView(b, bp);
                }
                TextView chevron = label("›", 22f, TEXT_MUTED, false);
                LinearLayout.LayoutParams chevLp = new LinearLayout.LayoutParams(-2, -2);
                chevLp.setMarginStart(dp(12));
                badges.addView(chevron, chevLp);
                card.addView(badges);

                holder = new RowHolder(indexBadge, name, meta, movedBadge, uhdBadge, hdBadge, lockBadge);
                card.setTag(holder);
                convertView = card;
            } else {
                holder = (RowHolder) convertView.getTag();
            }

            RowItem item = visible.get(position);
            Channel ch = item.channel;
            holder.index.setText(String.format(Locale.US, "%02d", item.position));
            holder.name.setText(ch.name);
            holder.meta.setText(getString(R.string.original_number, ch.number == null ? "—" : ch.number.toString()));

            String upper = ch.name.toUpperCase(Locale.ROOT);
            boolean isUhd = upper.matches(".*(?:^|[^A-Z0-9])(4K|UHD)(?:[^A-Z0-9]|$).*");
            boolean isHd = !isUhd && upper.matches(".*(?:^|[^A-Z0-9])(HD|FHD)(?:[^A-Z0-9]|$).*");
            holder.moved.setVisibility(item.moved ? View.VISIBLE : View.GONE);
            holder.uhd.setVisibility(isUhd ? View.VISIBLE : View.GONE);
            holder.hd.setVisibility(isHd ? View.VISIBLE : View.GONE);
            holder.locked.setVisibility(Boolean.TRUE.equals(ch.scrambled) ? View.VISIBLE : View.GONE);
            return convertView;
        }
    }

    private static final class RowHolder {
        final TextView index, name, meta, moved, uhd, hd, locked;
        RowHolder(TextView index, TextView name, TextView meta, TextView moved, TextView uhd, TextView hd, TextView locked) {
            this.index = index; this.name = name; this.meta = meta;
            this.moved = moved; this.uhd = uhd; this.hd = hd; this.locked = locked;
        }
    }

    private void channelActions(Channel channel) {
        if (loading || isTvBusy()) return;
        String[] choices = {
            getString(R.string.move_up), getString(R.string.move_down),
            getString(R.string.move_top), getString(R.string.move_bottom),
            getString(R.string.move_number)
        };
        new AlertDialog.Builder(this).setTitle(channel.name).setItems(choices, (dialog, which) -> {
            int from = editor.document().channels.indexOf(channel), size = editor.document().channels.size();
            if (which == 4) {
                EditText number = new EditText(this);
                number.setInputType(InputType.TYPE_CLASS_NUMBER);
                number.setSingleLine(true);
                number.setTextColor(TEXT_PRIMARY);
                number.setHintTextColor(TEXT_MUTED);
                number.setBackgroundResource(R.drawable.bg_search);
                number.setPadding(dp(16), dp(12), dp(16), dp(12));
                LinearLayout box = new LinearLayout(this);
                box.setPadding(dp(24), dp(12), dp(24), dp(8));
                box.addView(number, new LinearLayout.LayoutParams(-1, -2));
                new AlertDialog.Builder(this).setTitle(R.string.move_number).setView(box)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.move, (d, w) -> {
                        try { int to = Integer.parseInt(number.getText().toString()) - 1; edit(() -> editor.move(from, to)); }
                        catch (NumberFormatException e) { showStatus(getString(R.string.invalid_number)); }
                    }).show();
            } else {
                int to = which == 0 ? Math.max(0, from - 1) : which == 1 ? Math.min(size - 1, from + 1) : which == 2 ? 0 : size - 1;
                edit(() -> editor.move(from, to));
            }
        }).show();
    }

    private boolean isTvBusy() {
        if (!BuildConfig.TV_ACCESSIBILITY_ENABLED) return false;
        TvAccessibilityService service = TvAccessibilityService.active();
        return service != null && service.busy();
    }
    private void edit(Runnable mutation) {
        if (editor.document() == null || loading) { showStatus(getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.import_first : R.string.import_first_offline)); return; }
        if (isTvBusy()) { showStatus(getString(R.string.operation_busy)); return; }
        try { mutation.run(); render(); save(false); } catch (Exception e) { error(e); }
    }
    private void save(boolean backup) {
        ChannelDocument doc = editor.document();
        io.execute(() -> {
            try { store.save(doc, backup); }
            catch (Exception e) { runOnUiThread(() -> error(e)); }
        });
    }

    private void importFile() {
        if (isTvBusy()) { showStatus(getString(R.string.operation_busy)); return; }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/csv", "text/plain", "application/octet-stream"});
        try { startActivityForResult(intent, IMPORT); } catch (ActivityNotFoundException e) { showStatus(getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.no_file_picker : R.string.no_file_picker_offline)); }
    }
    private void exportFile(boolean csv) {
        ChannelDocument doc = editor.document();
        if (doc == null) { showStatus(getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.import_first : R.string.import_first_offline)); return; }
        try { pendingExport = csv ? ChannelCodec.csv(doc) : ChannelCodec.json(doc); }
        catch (Exception e) { error(e); return; }
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType(csv ? "text/csv" : "application/json").putExtra(Intent.EXTRA_TITLE, csv ? "channel-order.csv" : "channel-order.json");
        try { startActivityForResult(intent, csv ? EXPORT_CSV : EXPORT_JSON); }
        catch (ActivityNotFoundException e) { pendingExport = null; showStatus(getString(BuildConfig.TV_ACCESSIBILITY_ENABLED ? R.string.no_file_picker : R.string.no_file_picker_offline)); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) { pendingExport = null; return; }
        Uri uri = data.getData();
        String output = pendingExport; pendingExport = null;
        loading = true; enableActions(false);
        io.execute(() -> {
            try {
                if (request == IMPORT) {
                    ChannelDocument doc;
                    try (InputStream input = getContentResolver().openInputStream(uri)) {
                        if (input == null) throw new java.io.IOException(getString(R.string.file_unavailable));
                        ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int count;
                        while ((count = input.read(buffer)) != -1) {
                            if (bytes.size() + count > 5 * 1024 * 1024) throw new java.io.IOException(getString(R.string.file_too_large));
                            bytes.write(buffer, 0, count);
                        }
                        doc = ChannelCodec.parse(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
                    }
                    store.save(doc, true);
                    runOnUiThread(() -> { editor.load(doc); render(); showStatus(getString(R.string.imported)); });
                } else if (request == EXPORT_JSON || request == EXPORT_CSV) {
                    if (output == null) throw new java.io.IOException(getString(R.string.export_retry));
                    try (OutputStream stream = getContentResolver().openOutputStream(uri, "wt")) {
                        if (stream == null) throw new java.io.IOException(getString(R.string.file_unavailable));
                        stream.write(output.getBytes(StandardCharsets.UTF_8));
                    }
                    runOnUiThread(() -> showStatus(getString(R.string.exported)));
                }
            } catch (Exception e) { runOnUiThread(() -> error(e)); }
            finally { runOnUiThread(() -> { loading = false; enableActions(true); }); }
        });
    }

    private void restore() {
        if (isTvBusy()) { showStatus(getString(R.string.operation_busy)); return; }
        confirm(getString(R.string.restore_question), () -> {
            loading = true; enableActions(false);
            io.execute(() -> {
                try {
                    ChannelDocument doc = store.previous(); store.save(doc, true);
                    runOnUiThread(() -> { editor.load(doc); render(); showStatus(getString(R.string.restored)); });
                } catch (Exception e) { runOnUiThread(() -> error(e)); }
                finally { runOnUiThread(() -> { loading = false; enableActions(true); }); }
            });
        });
    }

    private void readTv() { accessibility(false, 0); }
    private void applyToTv(int maxMoves) {
        if (editor.document() == null) { showStatus(getString(R.string.import_first)); return; }
        confirm(getString(R.string.write_consent), () -> accessibility(true, maxMoves));
    }
    private void accessibility(boolean write, int maxMoves) {
        if (!BuildConfig.TV_ACCESSIBILITY_ENABLED) return;
        if (Build.VERSION.SDK_INT < 33) { message(getString(R.string.compatibility), getString(R.string.android_13_required)); return; }
        try { getPackageManager().getPackageInfo(TvScreen.PACKAGE, 0); }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { message(getString(R.string.compatibility), getString(R.string.adapter_unavailable)); return; }
        TvAccessibilityService service = TvAccessibilityService.active();
        boolean consented = getSharedPreferences("consent", MODE_PRIVATE).getBoolean("accessibility", false);
        if (service == null || !consented) {
            new AlertDialog.Builder(this).setTitle(R.string.accessibility_disclosure_title).setMessage(R.string.accessibility_disclosure)
                .setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.open_settings, (d, w) -> {
                    getSharedPreferences("consent", MODE_PRIVATE).edit().putBoolean("accessibility", true).apply();
                    if (service != null) { accessibility(write, maxMoves); return; }
                    try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                    catch (ActivityNotFoundException e) { showStatus(getString(R.string.settings_unavailable)); }
                }).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle(write ? R.string.apply_order : R.string.read_tv).setMessage(R.string.open_tv_instructions)
            .setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.start, (d, w) -> {
                try {
                    if (write) service.startApply(editor.document(), maxMoves); else service.startRead();
                    Intent tv = getPackageManager().getLeanbackLaunchIntentForPackage(TvScreen.PACKAGE);
                    if (tv == null) tv = getPackageManager().getLaunchIntentForPackage(TvScreen.PACKAGE);
                    if (tv != null) startActivity(tv); else showStatus(getString(R.string.open_tv_manually));
                } catch (Exception e) { error(e); }
            }).show();
    }

    private void compatibility() {
        if (!BuildConfig.TV_ACCESSIBILITY_ENABLED) {
            message(getString(R.string.compatibility), getString(R.string.compatibility_details_release, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE));
            return;
        }
        String version;
        try { PackageInfo info = getPackageManager().getPackageInfo(TvScreen.PACKAGE, 0); version = info.versionName; }
        catch (android.content.pm.PackageManager.NameNotFoundException e) { version = getString(R.string.not_installed); }
        message(getString(R.string.compatibility), getString(R.string.compatibility_details, Build.MANUFACTURER, Build.MODEL, Build.VERSION.RELEASE, version,
            BuildConfig.TV_WRITE_ENABLED ? getString(R.string.experimental_write) : getString(R.string.write_disabled)));
    }

    private void loadSample() {
        if (isTvBusy()) { showStatus(getString(R.string.operation_busy)); return; }
        confirm(getString(R.string.sample_question), () -> {
            List<Channel> channels = Arrays.asList(
                new Channel(1, "Channel One HD", 1, false),
                new Channel(2, "World News", 2, false),
                new Channel(3, "Cinema UHD", 3, true),
                new Channel(4, "Nature", 4, false),
                new Channel(5, "Music HD", 5, false));
            editor.load(new ChannelDocument(getString(R.string.sample_device), "sample", Instant.now().toString(), channels));
            render(); save(true);
        });
    }

    private void addSection(int titleRes, boolean first) {
        TextView header = label(getString(titleRes), 10.5f, TEXT_MUTED, true);
        header.setLetterSpacing(0.12f);
        header.setFocusable(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = first ? dp(2) : dp(12);
        lp.bottomMargin = dp(6);
        lp.setMarginStart(dp(4));
        actions.addView(header, lp);
    }

    private Button addAction(int labelRes, Runnable action, int bgRes, boolean primary, int leftFocusId) {
        Button button = new Button(this);
        button.setText(labelRes);
        button.setTextSize(13.5f);
        button.setAllCaps(false);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setPadding(dp(16), 0, dp(16), 0);
        button.setTextColor(primary ? Color.WHITE : TEXT_PRIMARY);
        if (primary) button.setTypeface(null, Typeface.BOLD);
        button.setBackgroundResource(bgRes);
        button.setMinHeight(dp(44));
        button.setNextFocusLeftId(leftFocusId);
        button.setOnFocusChangeListener((v, hasFocus) -> {
            float scale = hasFocus ? 1.03f : 1.0f;
            v.animate().scaleX(scale).scaleY(scale).setDuration(120).start();
            v.setElevation(hasFocus ? dp(6) : 0f);
        });
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, dp(44));
        layout.bottomMargin = dp(6);
        actions.addView(button, layout);
        actionButtons.add(button);
        button.setOnClickListener(v -> { if (!loading) action.run(); });
        return button;
    }

    private TextView label(String value, float sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(null, Typeface.BOLD);
        return view;
    }

    private TextView pill(String text, int bgRes, int textColor, float sizeSp) {
        TextView view = label(text, sizeSp, textColor, true);
        view.setBackgroundResource(bgRes);
        view.setPadding(dp(8), dp(3), dp(8), dp(3));
        view.setLetterSpacing(0.06f);
        return view;
    }

    private int dp(int value) { return Math.round(getResources().getDisplayMetrics().density * value); }
    private void showStatus(String value) {
        if (!isDestroyed()) status.setText(value == null || value.isEmpty() ? getString(R.string.intro) : value);
    }
    private void error(Exception e) { showStatus(getString(R.string.error_detail, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage())); }
    private void enableActions(boolean enabled) {
        if (isDestroyed()) return;
        for (Button b : actionButtons) b.setEnabled(enabled);
    }
    private void confirm(String question, Runnable confirmed) {
        new AlertDialog.Builder(this).setMessage(question)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.continue_action, (d, w) -> confirmed.run()).show();
    }
    private void message(String title, String body) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(body).setPositiveButton(android.R.string.ok, null).show();
    }
}
