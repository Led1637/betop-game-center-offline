package com.example.communityui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Standalone community page. No external SDKs or game-app dependencies. */
public final class CommunityActivity extends Activity {
    private static final int RED = 0xffa92336;
    private static final int RED_SOFT = 0xffffeef0;
    private static final int BG = 0xfff5f6f8;
    private static final int INK = 0xff242b35;
    private static final int MUTED = 0xff697482;
    private static final int BORDER = 0xffe5e8ed;
    private static final int WHITE = 0xffffffff;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setStatusBarColor(RED);
            getWindow().setNavigationBarColor(BG);
        }

        LinearLayout root = column();
        root.setBackgroundColor(BG);
        setContentView(root);
        renderHeader(root);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout body = column();
        body.setPadding(dp(16), dp(18), dp(16), dp(28));
        scroll.addView(body);

        try {
            JSONObject config = loadConfig();
            renderPublicGroups(body, config);
            renderInternalGroup(body, config);
            note(body, "群状态来自本地配置，实际名额以 QQ 页面为准。", MUTED, 12);
        } catch (Exception error) {
            LinearLayout panel = card(body);
            heading(panel, "配置读取失败");
            note(panel, "请检查 assets/community.json 的 JSON 格式，或删除它以使用示例配置。", RED, 14);
        }
    }

    private void renderHeader(LinearLayout root) {
        LinearLayout header = column();
        header.setBackgroundColor(RED);
        header.setPadding(dp(20), dp(28), dp(20), dp(22));
        root.addView(header);

        TextView title = label("交流群", 26, WHITE, true);
        header.addView(title);
        TextView subtitle = label("普通群交流 · 内部群申请", 13, 0xffffdde2, false);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = dp(8);
        header.addView(subtitle, subtitleParams);
    }

    private void renderPublicGroups(LinearLayout body, JSONObject config) {
        LinearLayout section = card(body);
        heading(section, config.optString("title", "丸子交流群"));
        note(section, "直接查看普通群，或先复制群号在 QQ 中搜索。", MUTED, 13);

        JSONArray groups = config.optJSONArray("groups");
        if (groups == null || groups.length() == 0) {
            note(section, "暂无已配置的普通群。", MUTED, 13);
            return;
        }

        for (int index = 0; index < groups.length(); index++) {
            JSONObject item = groups.optJSONObject(index);
            if (item != null) {
                addGroup(section, item);
            }
        }
    }

    private void addGroup(LinearLayout section, JSONObject group) {
        String name = group.optString("name", "交流群");
        String qq = group.optString("qq", "").trim();
        String status = group.optString("status", "请确认");
        String inviteUrl = group.optString("inviteUrl", "").trim();

        LinearLayout item = column();
        item.setPadding(dp(14), dp(14), dp(14), dp(14));
        item.setBackground(shape(0xfff9fafc, 12, BORDER));
        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(-1, -2);
        itemParams.topMargin = dp(12);
        section.addView(item, itemParams);

        LinearLayout top = row();
        top.setGravity(Gravity.CENTER_VERTICAL);
        item.addView(top);

        LinearLayout titles = column();
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        titles.addView(label(name, 16, INK, true));
        TextView number = label(qq.isEmpty() ? "群号待配置" : "群号 " + qq, 13, MUTED, false);
        LinearLayout.LayoutParams numberParams = new LinearLayout.LayoutParams(-1, -2);
        numberParams.topMargin = dp(5);
        titles.addView(number, numberParams);

        boolean available = "有位".equals(status);
        TextView chip = label(status, 12, available ? 0xff23704c : 0xff865f36, true);
        chip.setPadding(dp(10), dp(6), dp(10), dp(6));
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(shape(available ? 0xffe3f4ea : 0xfff9efe0, 12, 0));
        chip.setContentDescription("群状态：" + status);
        top.addView(chip);

        LinearLayout actions = row();
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, -2);
        actionsParams.topMargin = dp(12);
        item.addView(actions, actionsParams);

        Button copy = button("复制群号", false);
        actions.addView(copy, new LinearLayout.LayoutParams(0, dp(48), 1));
        copy.setEnabled(!qq.isEmpty());
        copy.setOnClickListener(view -> copyToClipboard(name + "群号", qq));

        Button join = button(available ? "加入群聊" : "查看群聊", true);
        LinearLayout.LayoutParams joinParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        joinParams.leftMargin = dp(10);
        actions.addView(join, joinParams);
        join.setEnabled(!inviteUrl.isEmpty());
        join.setOnClickListener(view -> openInvite(inviteUrl));

        if (inviteUrl.isEmpty()) {
            TextView hint = label("尚未配置群邀请链接", 12, MUTED, false);
            LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
            hintParams.topMargin = dp(8);
            item.addView(hint, hintParams);
        }
    }

    private void renderInternalGroup(LinearLayout body, JSONObject config) {
        JSONObject internal = config.optJSONObject("internal");
        if (internal == null) {
            internal = new JSONObject();
        }
        String inviteUrl = internal.optString("inviteUrl", "").trim();

        LinearLayout section = card(body);
        heading(section, internal.optString("title", "宏资源内部群"));
        note(section, "申请前请联系管理并阅读审核要求。", MUTED, 13);

        LinearLayout steps = column();
        steps.setPadding(dp(12), dp(12), dp(12), dp(12));
        steps.setBackground(shape(RED_SOFT, 12, 0));
        LinearLayout.LayoutParams stepParams = new LinearLayout.LayoutParams(-1, -2);
        stepParams.topMargin = dp(10);
        section.addView(steps, stepParams);
        note(steps, "01  联系管理员", RED, 13);
        note(steps, "02  提交资料与审核视频", RED, 13);
        note(steps, "03  审核后申请加入", RED, 13);

        TextView adminsTitle = label("联系管理员", 15, INK, true);
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(-1, -2);
        headingParams.topMargin = dp(20);
        section.addView(adminsTitle, headingParams);

        JSONArray admins = config.optJSONArray("admins");
        if (admins != null) {
            for (int index = 0; index < admins.length(); index++) {
                JSONObject admin = admins.optJSONObject(index);
                if (admin != null) {
                    addAdmin(section, admin);
                }
            }
        }

        TextView requirementsTitle = label("审核要求", 15, INK, true);
        LinearLayout.LayoutParams requirementsTitleParams = new LinearLayout.LayoutParams(-1, -2);
        requirementsTitleParams.topMargin = dp(18);
        section.addView(requirementsTitle, requirementsTitleParams);

        LinearLayout requirementList = column();
        requirementList.setVisibility(View.GONE);
        JSONArray requirements = internal.optJSONArray("requirements");
        if (requirements != null) {
            for (int index = 0; index < requirements.length(); index++) {
                String requirement = requirements.optString(index, "");
                if (!requirement.isEmpty()) {
                    note(requirementList, (index + 1) + ". " + requirement, MUTED, 13);
                }
            }
        }

        Button expand = button("展开审核要求", false);
        LinearLayout.LayoutParams expandParams = new LinearLayout.LayoutParams(-1, dp(48));
        expandParams.topMargin = dp(10);
        section.addView(expand, expandParams);
        LinearLayout.LayoutParams requirementsParams = new LinearLayout.LayoutParams(-1, -2);
        requirementsParams.topMargin = dp(12);
        section.addView(requirementList, requirementsParams);
        expand.setOnClickListener(view -> {
            boolean opening = requirementList.getVisibility() != View.VISIBLE;
            requirementList.setVisibility(opening ? View.VISIBLE : View.GONE);
            expand.setText(opening ? "收起审核要求" : "展开审核要求");
            expand.setContentDescription(opening ? "收起审核要求" : "展开审核要求");
        });

        CheckBox confirmed = new CheckBox(this);
        confirmed.setText("我已联系管理，并阅读审核要求");
        confirmed.setTextSize(14);
        confirmed.setTextColor(INK);
        confirmed.setMinHeight(dp(48));
        LinearLayout.LayoutParams confirmedParams = new LinearLayout.LayoutParams(-1, -2);
        confirmedParams.topMargin = dp(12);
        section.addView(confirmed, confirmedParams);

        Button apply = button("打开 QQ 内部群申请", true);
        LinearLayout.LayoutParams applyParams = new LinearLayout.LayoutParams(-1, dp(48));
        applyParams.topMargin = dp(8);
        section.addView(apply, applyParams);
        apply.setEnabled(false);
        apply.setOnClickListener(view -> openInvite(inviteUrl));
        confirmed.setOnCheckedChangeListener((view, checked) ->
                apply.setEnabled(checked && !inviteUrl.isEmpty()));

        if (inviteUrl.isEmpty()) {
            note(section, "内部群邀请链接尚未配置，暂时无法申请。", MUTED, 12);
        }
        note(section, "勾选代表已阅读要求，审核结果由群管理决定。", MUTED, 12);
    }

    private void addAdmin(LinearLayout section, JSONObject admin) {
        String name = admin.optString("name", "管理员");
        String qq = admin.optString("qq", "").trim();
        LinearLayout line = row();
        line.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, -2);
        lineParams.topMargin = dp(10);
        section.addView(line, lineParams);

        LinearLayout details = column();
        line.addView(details, new LinearLayout.LayoutParams(0, -2, 1));
        details.addView(label(name, 14, INK, true));
        details.addView(label(qq.isEmpty() ? "QQ 待配置" : "QQ " + qq, 12, MUTED, false));

        Button copy = button("复制 QQ", false);
        line.addView(copy, new LinearLayout.LayoutParams(dp(96), dp(48)));
        copy.setEnabled(!qq.isEmpty());
        copy.setOnClickListener(view -> copyToClipboard(name + " QQ", qq));
    }

    private JSONObject loadConfig() throws Exception {
        try {
            return new JSONObject(readAsset("community.json"));
        } catch (FileNotFoundException missing) {
            return new JSONObject(readAsset("community.example.json"));
        }
    }

    private String readAsset(String name) throws Exception {
        try (InputStream input = getAssets().open(name);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[2048];
            int count;
            while ((count = input.read(chunk)) != -1) {
                if (buffer.size() + count > 65536) {
                    throw new IllegalArgumentException("配置文件过大");
                }
                buffer.write(chunk, 0, count);
            }
            return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private void copyToClipboard(String label, String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || value.isEmpty()) {
            Toast.makeText(this, "无法复制，请检查配置", Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value));
        if (Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, "已复制" + label, Toast.LENGTH_SHORT).show();
        }
    }

    private void openInvite(String rawUrl) {
        Uri uri = Uri.parse(rawUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !"qun.qq.com".equalsIgnoreCase(uri.getHost())) {
            Toast.makeText(this, "群链接无效，请检查本地配置", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception error) {
            Toast.makeText(this, "未能打开链接，请检查 QQ 或浏览器", Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        return layout;
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout panel = column();
        panel.setPadding(dp(16), dp(16), dp(16), dp(18));
        panel.setBackground(shape(WHITE, 16, BORDER));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(14);
        parent.addView(panel, params);
        return panel;
    }

    private void heading(LinearLayout parent, String text) {
        TextView title = label(text, 17, INK, true);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(6);
        parent.addView(title, params);
    }

    private void note(LinearLayout parent, String text, int color, int size) {
        TextView line = label(text, size, color, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(6);
        parent.addView(line, params);
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(dp(3), 1f);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setPadding(dp(8), dp(7), dp(8), dp(7));
        button.setMinHeight(dp(48));

        StateListDrawable backgrounds = new StateListDrawable();
        backgrounds.addState(new int[]{-android.R.attr.state_enabled},
                shape(0xffeef0f3, 10, BORDER));
        backgrounds.addState(new int[]{android.R.attr.state_pressed},
                shape(primary ? 0xff8b1c2c : 0xffffdee4, 10, 0));
        backgrounds.addState(new int[0],
                shape(primary ? RED : RED_SOFT, 10, 0));
        button.setBackground(backgrounds);
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[0]},
                new int[]{0xff9ca3ac, primary ? WHITE : RED}));
        return button;
    }

    private GradientDrawable shape(int fill, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) {
            drawable.setStroke(dp(1), stroke);
        }
        return drawable;
    }

    private int dp(float value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }
}
