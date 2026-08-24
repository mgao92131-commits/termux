package com.termux.app.terminal;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.termux.R;
import com.termux.app.TermuxActivity;
import com.termux.shared.termux.shell.command.runner.terminal.TermuxSession;
import com.termux.shared.theme.NightMode;
import com.termux.shared.theme.ThemeUtils;
import com.termux.terminal.TerminalSession;

import java.util.List;

public class TermuxSessionsListViewController extends ArrayAdapter<TermuxSession> implements AdapterView.OnItemClickListener, AdapterView.OnItemLongClickListener {

    final TermuxActivity mActivity;

    final StyleSpan boldSpan = new StyleSpan(Typeface.BOLD);
    final StyleSpan italicSpan = new StyleSpan(Typeface.ITALIC);

    public TermuxSessionsListViewController(TermuxActivity activity, List<TermuxSession> sessionList) {
        super(activity.getApplicationContext(), R.layout.item_terminal_sessions_list, sessionList);
        this.mActivity = activity;
    }

    @SuppressLint("SetTextI18n")
    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View sessionRowView = convertView;
        if (sessionRowView == null) {
            LayoutInflater inflater = mActivity.getLayoutInflater();
            sessionRowView = inflater.inflate(R.layout.item_terminal_sessions_list, parent, false);
        }

        TextView sessionTitleView = sessionRowView.findViewById(R.id.session_title);
        TextView sessionSubtitleView = sessionRowView.findViewById(R.id.session_subtitle);
        ImageButton closeButton = sessionRowView.findViewById(R.id.session_close_button);

        TerminalSession sessionAtRow = getItem(position).getTerminalSession();
        if (sessionAtRow == null) {
            sessionTitleView.setText("null session");
            if (sessionSubtitleView != null) sessionSubtitleView.setVisibility(View.GONE);
            return sessionRowView;
        }

        boolean isHomeSessionList = parent.getId() == R.id.home_terminal_sessions_list;
        boolean shouldEnableDarkTheme = isHomeSessionList || ThemeUtils.shouldEnableDarkTheme(mActivity, NightMode.getAppNightMode().getName());

        sessionRowView.setBackground(
            ContextCompat.getDrawable(mActivity, isHomeSessionList ?
                R.drawable.session_home_item_background : shouldEnableDarkTheme ?
                R.drawable.session_background_black_selected :
                R.drawable.session_background_selected)
        );
        sessionRowView.setActivated(sessionAtRow.equals(mActivity.getCurrentSession()));

        String name = normalizeSessionLabel(sessionAtRow.mSessionName);
        String sessionTitle = normalizeSessionLabel(sessionAtRow.getTitle());
        String cwd = normalizeSessionLabel(sessionAtRow.getCwd());
        if (cwd != null) {
            if (cwd.equals(com.termux.shared.termux.TermuxConstants.TERMUX_HOME_DIR_PATH)) {
                cwd = "~";
            } else {
                cwd = com.termux.shared.termux.file.TermuxFileUtils.getUnExpandedTermuxPath(cwd);
            }
        }

        // Match the terminal page AppBar: name first, then terminal title, then working directory.
        String numberPart = "[" + (position + 1) + "]";
        String firstLine;
        String subtitle = null;
        if (name != null) {
            firstLine = name;
            subtitle = sessionTitle != null ? sessionTitle : cwd;
        } else {
            firstLine = sessionTitle != null ? sessionTitle : cwd;
        }

        String fullFirstLine = firstLine == null ? numberPart : numberPart + " " + firstLine;
        SpannableString firstLineStyled = new SpannableString(fullFirstLine);
        firstLineStyled.setSpan(new StyleSpan(Typeface.BOLD), 0, fullFirstLine.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sessionTitleView.setText(firstLineStyled);

        // Only named sessions need a second line; hide duplicate details.
        if (sessionSubtitleView != null) {
            if (subtitle != null && !subtitle.equals(firstLine)) {
                sessionSubtitleView.setText(subtitle);
                sessionSubtitleView.setVisibility(View.VISIBLE);
            } else {
                sessionSubtitleView.setText(null);
                sessionSubtitleView.setVisibility(View.GONE);
            }
        }

        boolean sessionRunning = sessionAtRow.isRunning();

        if (sessionRunning) {
            sessionTitleView.setPaintFlags(sessionTitleView.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
        } else {
            sessionTitleView.setPaintFlags(sessionTitleView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        }
        int defaultColor = shouldEnableDarkTheme ? Color.WHITE : Color.BLACK;
        int color = sessionRunning || sessionAtRow.getExitStatus() == 0 ? defaultColor : Color.RED;
        sessionTitleView.setTextColor(color);

        if (sessionSubtitleView != null) {
            int subtitleColor = shouldEnableDarkTheme ? Color.LTGRAY : Color.DKGRAY;
            sessionSubtitleView.setTextColor(subtitleColor);
        }

        // Close button: kill the session and remove it
        if (closeButton != null) {
            int tintColor = shouldEnableDarkTheme ? Color.LTGRAY : Color.DKGRAY;
            closeButton.setColorFilter(tintColor);

            final TerminalSession sessionToClose = sessionAtRow;
            closeButton.setOnClickListener(v -> {
                // Kill the process if still running
                sessionToClose.finishIfRunning();
                // Remove the session
                mActivity.getTermuxTerminalSessionClient().removeFinishedSession(sessionToClose);
            });
        }

        return sessionRowView;
    }

    private static String normalizeSessionLabel(String value) {
        if (TextUtils.isEmpty(value)) return null;

        String normalizedValue = value.replace('\r', ' ').replace('\n', ' ').trim();
        return TextUtils.isEmpty(normalizedValue) ? null : normalizedValue;
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        TermuxSession clickedSession = getItem(position);
        mActivity.getTermuxTerminalSessionClient().setCurrentSession(clickedSession.getTerminalSession());
        mActivity.showTerminalPage();
    }

    @Override
    public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
        final TermuxSession selectedSession = getItem(position);
        mActivity.getTermuxTerminalSessionClient().renameSession(selectedSession.getTerminalSession());
        return true;
    }

}
