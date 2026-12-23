package com.kilnstead.layoutlab;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Inflates one of the five genuine XML layout implementations of the identical
 * Kilnstead sample workshop screen, selected via {@link #EXTRA_LAYOUT_TYPE}.
 */
public class LayoutDemoActivity extends AppCompatActivity {

    public static final String EXTRA_LAYOUT_TYPE = "com.kilnstead.layoutlab.EXTRA_LAYOUT_TYPE";

    public static final String TYPE_LINEAR = "linear";
    public static final String TYPE_RELATIVE = "relative";
    public static final String TYPE_TABLE = "table";
    public static final String TYPE_FRAME = "frame";
    public static final String TYPE_CONSTRAINT = "constraint";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());

        String layoutType = getIntent().getStringExtra(EXTRA_LAYOUT_TYPE);
        setContentView(resolveLayoutResId(layoutType));

        View root = findViewById(R.id.demoRoot);
        if (root != null) {
            final int baseLeft = root.getPaddingLeft();
            final int baseTop = root.getPaddingTop();
            final int baseRight = root.getPaddingRight();
            final int baseBottom = root.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(
                        baseLeft + bars.left,
                        baseTop + bars.top,
                        baseRight + bars.right,
                        baseBottom + bars.bottom
                );
                return insets;
            });
        }

        View btnSave = findViewById(R.id.btnSave);
        if (btnSave != null) {
            btnSave.setOnClickListener(v ->
                    Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show()
            );
        }

        View btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    /**
     * Resolves a layout key to its XML resource ID, defaulting safely to {@link R.layout#layout_linear}.
     */
    @LayoutRes
    public static int resolveLayoutResId(@Nullable String layoutType) {
        if (layoutType == null) {
            return R.layout.layout_linear;
        }
        switch (layoutType) {
            case TYPE_RELATIVE:
                return R.layout.layout_relative;
            case TYPE_TABLE:
                return R.layout.layout_table;
            case TYPE_FRAME:
                return R.layout.layout_frame;
            case TYPE_CONSTRAINT:
                return R.layout.layout_constraint;
            case TYPE_LINEAR:
            default:
                return R.layout.layout_linear;
        }
    }
}

