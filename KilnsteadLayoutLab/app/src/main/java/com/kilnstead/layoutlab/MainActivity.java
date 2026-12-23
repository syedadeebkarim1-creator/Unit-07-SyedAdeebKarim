package com.kilnstead.layoutlab;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Selector hub launching the same Kilnstead workshop screen rendered with five genuine
 * Android root layouts: LinearLayout, RelativeLayout, TableLayout, FrameLayout, and ConstraintLayout.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.mainRoot);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }

        findViewById(R.id.btnLinear).setOnClickListener(v -> openLayout(LayoutDemoActivity.TYPE_LINEAR));
        findViewById(R.id.btnRelative).setOnClickListener(v -> openLayout(LayoutDemoActivity.TYPE_RELATIVE));
        findViewById(R.id.btnTable).setOnClickListener(v -> openLayout(LayoutDemoActivity.TYPE_TABLE));
        findViewById(R.id.btnFrame).setOnClickListener(v -> openLayout(LayoutDemoActivity.TYPE_FRAME));
        findViewById(R.id.btnConstraint).setOnClickListener(v -> openLayout(LayoutDemoActivity.TYPE_CONSTRAINT));
    }

    private void openLayout(String layoutType) {
        Intent intent = new Intent(this, LayoutDemoActivity.class);
        intent.putExtra(LayoutDemoActivity.EXTRA_LAYOUT_TYPE, layoutType);
        startActivity(intent);
    }
}

