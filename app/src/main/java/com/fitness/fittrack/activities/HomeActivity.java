package com.fitness.fittrack.activities;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.fitness.fittrack.R;
import com.fitness.fittrack.models.User;
import com.fitness.fittrack.models.WorkoutSession;
import com.fitness.fittrack.utils.FirebaseHelper;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private TextView tvW, tvB, tvS, tvAi;
    private BarChart chart;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); setContentView(R.layout.activity_home);
        tvW=findViewById(R.id.tvWelcome); tvB=findViewById(R.id.tvBmi); tvS=findViewById(R.id.tvSuggestion);
        tvAi=findViewById(R.id.tvAiStatus); chart=findViewById(R.id.barChart);
        
        setupChart();

        // Bat dau phien tap -> SetupActivity
        findViewById(R.id.btnRunning).setOnClickListener(v -> goSetup("running"));
        findViewById(R.id.btnPushUp).setOnClickListener(v -> goSetup("pushup"));
        findViewById(R.id.btnSitUp).setOnClickListener(v -> goSetup("situp"));
        findViewById(R.id.btnHistory).setOnClickListener(v -> startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.btnProfile).setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            FirebaseHelper.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class)); finish();
        });
    }

    private void goSetup(String type) {
        Intent i = new Intent(this, SetupActivity.class);
        i.putExtra("type", type);
        startActivity(i);
    }

    @Override protected void onResume() {
        super.onResume(); loadProfile(); loadChartData();
    }

    private void setupChart() {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        chart.getAxisLeft().setDrawGridLines(false);
        chart.getAxisRight().setEnabled(false);
    }

    private void loadChartData() {
        String uid = FirebaseHelper.getInstance().getUid();
        if (uid == null) return;
        FirebaseHelper.getInstance().getHistory(uid, task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                List<WorkoutSession> list = task.getResult().toObjects(WorkoutSession.class);
                updateChart(list);
                updateAiSuggestion(list);
            }
        });
    }

    private void updateChart(List<WorkoutSession> sessions) {
        float[] days = new float[7];
        Calendar cal = Calendar.getInstance();
        int currentDay = cal.get(Calendar.DAY_OF_WEEK); // Sun=1, Mon=2...

        for (WorkoutSession s : sessions) {
            if (s.getDate() == null) continue;
            cal.setTime(s.getDate().toDate());
            // Filter only last 7 days
            long diff = System.currentTimeMillis() - s.getDate().toDate().getTime();
            if (diff < 7 * 24 * 60 * 60 * 1000L) {
                int day = cal.get(Calendar.DAY_OF_WEEK);
                int idx = (day + 5) % 7; // Convert to 0=Mon...6=Sun
                days[idx] += (float) s.getCalories();
            }
        }

        List<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < 7; i++) entries.add(new BarEntry(i, days[i]));

        BarDataSet set = new BarDataSet(entries, "Calories");
        set.setColor(Color.BLACK);
        BarData data = new BarData(set);
        data.setBarWidth(0.5f);
        chart.setData(data);
        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(new String[]{"T2","T3","T4","T5","T6","T7","CN"}));
        chart.invalidate();
    }

    private void updateAiSuggestion(List<WorkoutSession> sessions) {
        if (sessions.isEmpty()) {
            tvAi.setText("Ban chua co du lieu tap luyen. Bat dau ngay thoi!");
            return;
        }
        int count = 0;
        long now = System.currentTimeMillis();
        for (WorkoutSession s : sessions) {
            if (now - s.getDate().toDate().getTime() < 3 * 24 * 60 * 60 * 1000L) count++;
        }
        if (count == 0) tvAi.setText("Canh bao: Ban da lười van dong 3 ngay qua!");
        else if (count < 3) tvAi.setText("Trạng thái: On dinh. Hay duy tri nhe!");
        else tvAi.setText("Tuyet voi: Ban dang tap luyen rat tich cuc!");
    }

    private void loadProfile() {
        String uid = FirebaseHelper.getInstance().getUid();
        if (uid == null) return;
        FirebaseHelper.getInstance().getProfile(uid, task -> {
            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                String name = task.getResult().getString("name");
                Double bmi = task.getResult().getDouble("bmi");
                tvW.setText("Xin chao, " + (name != null ? name : "") + "!");
                if (bmi != null && bmi > 0) {
                    tvB.setText("BMI: " + bmi + " - " + User.getBMICategory(bmi));
                    tvS.setText(User.getSuggestion(bmi));
                } else { tvB.setText("Chua tinh BMI"); tvS.setText("Vao Ho so de cap nhat"); }
            } else { tvW.setText("Xin chao!"); tvB.setText(""); tvS.setText(""); }
        });
    }
}
