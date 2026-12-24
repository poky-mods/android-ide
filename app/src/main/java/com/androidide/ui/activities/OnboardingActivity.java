package com.androidide.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.androidide.R;
import com.androidide.core.IdePreferences;
import com.androidide.core.SdkManager;
import com.androidide.util.TaskRunner;

/** Lightweight onboarding: downloads only SDK 30 android.jar, never a full toolchain. */
public final class OnboardingActivity extends AppCompatActivity {

    private static final int REQ_PERMISSIONS = 42;
    private ViewPager2 pager;
    private final TextView[] statusViews = new TextView[4];
    private ProgressBar setupProgress;
    private TextView setupStatus;
    private Button nextButton;
    private boolean setupRunning;
    private boolean setupSucceeded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        pager = findViewById(R.id.onboarding_pager);
        nextButton = findViewById(R.id.onboarding_next);
        pager.setAdapter(new SlidesAdapter());
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                nextButton.setText(position == 3 ? R.string.action_finish : R.string.action_continue);
            }
        });
        nextButton.setOnClickListener(v -> onNext());
    }

    private void onNext() {
        int page = pager.getCurrentItem();
        if (page == 1) {
            requestPermissionsIfNeeded();
            pager.setCurrentItem(2);
            return;
        }
        if (page == 2) {
            if (setupRunning) {
                return;
            }
            if (setupSucceeded || SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)) {
                IdePreferences.setSetupComplete(true);
                openMain();
                return;
            }
            startSetup();
            return;
        }
        if (page == 3) {
            IdePreferences.setSetupComplete(true);
            openMain();
            return;
        }
        pager.setCurrentItem(page + 1);
    }

    private void requestPermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            String[] perms = {Manifest.permission.POST_NOTIFICATIONS};
            if (ContextCompat.checkSelfPermission(this, perms[0]) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, perms, REQ_PERMISSIONS);
            }
        }
    }

    private void startSetup() {
        setupRunning = true;
        nextButton.setEnabled(false);
        setupStatus.setText(R.string.setup_downloading_sdk);
        setupProgress.setVisibility(View.VISIBLE);
        setupProgress.setIndeterminate(true);
        TaskRunner.run(() -> {
            SdkManager.ensurePlatform(IdePreferences.DEFAULT_SDK, (message, percent) ->
                    TaskRunner.onMain(() -> {
                        setupStatus.setText(message);
                        if (percent > 0) {
                            setupProgress.setIndeterminate(false);
                            setupProgress.setProgress(percent);
                        }
                    }));
            return true;
        }, new TaskRunner.ResultCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean result) {
                setupRunning = false;
                setupSucceeded = true;
                setupProgress.setVisibility(View.GONE);
                setupStatus.setText(R.string.setup_complete);
                nextButton.setEnabled(true);
                nextButton.setText(R.string.action_finish);
            }

            @Override
            public void onError(Throwable error) {
                setupRunning = false;
                setupProgress.setVisibility(View.GONE);
                setupStatus.setText(getString(R.string.setup_failed,
                        error.getMessage() == null ? error.toString() : error.getMessage()));
                nextButton.setEnabled(true);
                nextButton.setText(R.string.action_retry);
            }
        });
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private final class SlidesAdapter extends FragmentStateAdapter {
        SlidesAdapter() {
            super(OnboardingActivity.this);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return OnboardingSlideFragment.newInstance(position);
        }

        @Override
        public int getItemCount() {
            return 4;
        }
    }

    /** One onboarding page; page 2 hosts the lightweight setup controls. */
    public static final class OnboardingSlideFragment extends androidx.fragment.app.Fragment {
        private static final String ARG_PAGE = "page";

        public static OnboardingSlideFragment newInstance(int page) {
            OnboardingSlideFragment fragment = new OnboardingSlideFragment();
            Bundle args = new Bundle();
            args.putInt(ARG_PAGE, page);
            fragment.setArguments(args);
            return fragment;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                                 @Nullable Bundle savedInstanceState) {
            int page = requireArguments().getInt(ARG_PAGE);
            View root = inflater.inflate(R.layout.fragment_onboarding_slide, container, false);
            TextView title = root.findViewById(R.id.slide_title);
            TextView body = root.findViewById(R.id.slide_body);
            switch (page) {
                case 0:
                    title.setText(R.string.onboarding_welcome_title);
                    body.setText(R.string.onboarding_welcome_body);
                    break;
                case 1:
                    title.setText(R.string.onboarding_permissions_title);
                    body.setText(R.string.onboarding_permissions_body);
                    break;
                case 2:
                    title.setText(R.string.onboarding_setup_title);
                    body.setText(R.string.onboarding_setup_body);
                    setupStatus = root.findViewById(R.id.slide_setup_status);
                    setupProgress = root.findViewById(R.id.slide_setup_progress);
                    if (SdkManager.isPlatformInstalled(IdePreferences.DEFAULT_SDK)) {
                        setupStatus.setText(R.string.setup_complete);
                    } else {
                        setupStatus.setText(R.string.setup_ready);
                    }
                    break;
                default:
                    title.setText(R.string.onboarding_finish_title);
                    body.setText(R.string.onboarding_finish_body);
                    break;
            }
            statusViews[page] = title;
            return root;
        }
    }
}
