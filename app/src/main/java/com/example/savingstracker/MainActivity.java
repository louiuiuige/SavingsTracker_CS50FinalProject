package com.example.savingstracker;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.yalantis.ucrop.UCrop;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

public class MainActivity extends AppCompatActivity implements GoalAdapter.OnGoalLongClickListener {

    private EditText etAmount, etSource;
    private AutoCompleteTextView spinnerGoals;
    private TextView tvTotal, tvQuote;
    private TextInputLayout tilAmount;
    private RecyclerView rvTransactions;
    private TransactionAdapter transactionAdapter;
    private GoalAdapter goalAdapter;
    private DrawerLayout drawerLayout;

    private ArrayList<SavingsEntry> transactionList = new ArrayList<>();
    private ArrayList<SavingGoal> goalList = new ArrayList<>();
    private double totalBalance = 0;
    private String currencySymbol = "₱";

    private Uri selectedImageUri = null;
    private ImageView ivPreviewInDialog = null;
    private View imagePlaceholderInDialog = null;
    
    private SavingGoal goalEditingPhoto = null;

    private static final String PREFS_NAME = "SavingsPrefs";
    private static final String KEY_GOALS = "goals";
    private static final String KEY_TRANSACTIONS = "transactions";
    private static final String KEY_TOTAL = "total_balance";
    private static final String KEY_CURRENCY = "currency_symbol";

    private final String[] quotes = {
            "A budget is telling your money where to go instead of wondering where it went. — Dave Ramsey",
            "Don't save what is left after spending. Instead, spend what is left after saving. — Warren Buffett",
            "A penny saved is a penny earned. — Benjamin Franklin",
            "Never spend your money before you have earned it. — Thomas Jefferson"
    };

    private final String[] currencies = {"₱ (PHP)", "$ (USD)", "€ (EUR)", "£ (GBP)", "¥ (JPY)", "₩ (KRW)"};
    private final String[] currencySymbols = {"₱", "$", "€", "£", "¥", "₩"};

    private final ActivityResultLauncher<String> mGetContent = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    startCrop(uri);
                }
            }
    );

    private final ActivityResultLauncher<Intent> cropLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    final Uri resultUri = UCrop.getOutput(result.getData());
                    if (resultUri != null) {
                        if (goalEditingPhoto != null) {
                            // Updating photo for an existing goal
                            String savedPath = copyImageToInternalStorage(resultUri);
                            goalEditingPhoto.setImageUri(savedPath);
                            goalEditingPhoto = null;
                            goalAdapter.notifyDataSetChanged();
                            saveData();
                            Toast.makeText(this, "Photo updated!", Toast.LENGTH_SHORT).show();
                        } else {
                            // Adding photo for a new goal in dialog
                            selectedImageUri = resultUri;
                            if (ivPreviewInDialog != null) {
                                ivPreviewInDialog.setImageURI(resultUri);
                                if (imagePlaceholderInDialog != null) {
                                    imagePlaceholderInDialog.setVisibility(View.GONE);
                                }
                            }
                        }
                    }
                } else if (result.getResultCode() == UCrop.RESULT_ERROR) {
                    final Throwable cropError = UCrop.getError(result.getData());
                    if (cropError != null) {
                        Toast.makeText(this, cropError.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private void startCrop(Uri uri) {
        String destinationFileName = "cropped_image_" + UUID.randomUUID().toString() + ".jpg";
        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(getCacheDir(), destinationFileName)));
        uCrop.withAspectRatio(16, 9);
        
        UCrop.Options options = new UCrop.Options();
        options.setCompressionFormat(android.graphics.Bitmap.CompressFormat.JPEG);
        options.setCompressionQuality(90);
        options.setToolbarColor(ContextCompat.getColor(this, R.color.primary_dark));
        // options.setStatusBarColor(ContextCompat.getColor(this, R.color.background_dark)); // Removed this line
        options.setToolbarWidgetColor(Color.WHITE);
        uCrop.withOptions(options);

        cropLauncher.launch(uCrop.getIntent(this));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        loadData();

        drawerLayout = findViewById(R.id.drawer_layout);
        ImageButton btnMenu = findViewById(R.id.btnMenu);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.inflateMenu(R.menu.nav_menu);
        navigationView.setNavigationItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_currency) {
                showCurrencyDialog();
                drawerLayout.closeDrawer(GravityCompat.START);
                return true;
            }
            return false;
        });

        etAmount = findViewById(R.id.etAmount);
        etSource = findViewById(R.id.etSource);
        spinnerGoals = findViewById(R.id.spinnerGoals);
        tilAmount = findViewById(R.id.tilAmount);

        Button btnAdd = findViewById(R.id.btnAdd);
        Button btnWithdraw = findViewById(R.id.btnWithdraw);
        Button btnAddGoal = findViewById(R.id.btnAddGoal);
        Button btnViewAllGoals = findViewById(R.id.btnViewAllGoals);

        tvTotal = findViewById(R.id.tvTotal);
        tvQuote = findViewById(R.id.tvQuote);

        rvTransactions = findViewById(R.id.rvTransactions);
        RecyclerView rvGoals = findViewById(R.id.rvGoals);

        transactionAdapter = new TransactionAdapter(transactionList, currencySymbol);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        rvTransactions.setAdapter(transactionAdapter);

        goalAdapter = new GoalAdapter(goalList, currencySymbol, this);
        rvGoals.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvGoals.setAdapter(goalAdapter);

        updateGoalSpinner();
        randomQuote();
        updateUI();

        btnAdd.setOnClickListener(v -> addEntry(false));
        btnWithdraw.setOnClickListener(v -> addEntry(true));
        btnAddGoal.setOnClickListener(v -> showAddGoalDialog());
        btnViewAllGoals.setOnClickListener(v -> showAllGoalsDialog());

        if (goalList.isEmpty()) {
            showInitialGoalPrompt();
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    MainActivity.super.onBackPressed();
                }
            }
        });
    }

    private void showCurrencyDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Currency");
        builder.setItems(currencies, (dialog, which) -> {
            currencySymbol = currencySymbols[which];
            tilAmount.setHint("Amount (" + currencySymbol + ")");
            
            transactionAdapter.setCurrencySymbol(currencySymbol);
            goalAdapter.setCurrencySymbol(currencySymbol);
            
            updateUI();
            saveData();
            Toast.makeText(this, "Currency changed to " + currencySymbol, Toast.LENGTH_SHORT).show();
        });
        builder.show();
    }

    private void showInitialGoalPrompt() {
        new AlertDialog.Builder(this)
                .setTitle("Welcome!")
                .setMessage("You don't have any savings goals yet. Let's create your first one to start saving!")
                .setPositiveButton("Create Goal", (d, w) -> showAddGoalDialog())
                .setCancelable(false)
                .show();
    }

    private void updateGoalSpinner() {
        ArrayList<String> goalTitles = new ArrayList<>();
        if (goalList.isEmpty()) {
            goalTitles.add("No goals created");
        } else {
            for (SavingGoal goal : goalList) {
                goalTitles.add(goal.getTitle());
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, goalTitles);
        spinnerGoals.setAdapter(adapter);
        spinnerGoals.setText(goalTitles.isEmpty() ? "" : goalTitles.get(0), false);
    }

    private void randomQuote() {
        Random r = new Random();
        tvQuote.setText(quotes[r.nextInt(quotes.length)]);
    }

    private void addEntry(boolean isWithdrawal) {
        if (goalList.isEmpty()) {
            Toast.makeText(this, "Please create a goal first", Toast.LENGTH_SHORT).show();
            return;
        }

        String amountText = etAmount.getText().toString();
        if (amountText.isEmpty()) {
            Toast.makeText(this, "Please enter an amount", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amount = Double.parseDouble(amountText);
            String selectedGoalTitle = spinnerGoals.getText().toString();
            SavingGoal selectedGoal = findGoalByTitle(selectedGoalTitle);

            if (selectedGoal == null) {
                Toast.makeText(this, "Invalid goal selected", Toast.LENGTH_SHORT).show();
                return;
            }

            if (isWithdrawal) {
                if (amount > selectedGoal.getCurrentAmount()) {
                    Toast.makeText(this, "Insufficient balance in this goal!", Toast.LENGTH_SHORT).show();
                    return;
                }
                selectedGoal.withdraw(amount);
                totalBalance -= amount;
            } else {
                selectedGoal.deposit(amount);
                totalBalance += amount;
            }

            String source = etSource.getText().toString();
            SavingsEntry entry = new SavingsEntry(amount, source, new Date(), isWithdrawal, selectedGoalTitle);
            transactionList.add(0, entry);

            etAmount.setText("");
            etSource.setText("");
            
            transactionAdapter.notifyItemInserted(0);
            rvTransactions.scrollToPosition(0);
            goalAdapter.notifyDataSetChanged();
            updateUI();
            saveData();
            
            Toast.makeText(this, isWithdrawal ? "Withdrawal recorded" : "Savings added!", Toast.LENGTH_SHORT).show();
            
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
        }
    }

    private SavingGoal findGoalByTitle(String title) {
        for (SavingGoal goal : goalList) {
            if (goal.getTitle().equals(title)) return goal;
        }
        return null;
    }

    private void showAddGoalDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_goal, null);
        builder.setView(view);

        EditText etGoalTitle = view.findViewById(R.id.etGoalTitle);
        EditText etGoalAmount = view.findViewById(R.id.etGoalAmount);
        TextInputLayout tilGoalAmount = view.findViewById(R.id.tilGoalAmount);
        if (tilGoalAmount != null) tilGoalAmount.setHint("Goal Amount (" + currencySymbol + ")");

        Button btnSave = view.findViewById(R.id.btnSave);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        MaterialCardView cvSelectImage = view.findViewById(R.id.cvSelectImage);
        ivPreviewInDialog = view.findViewById(R.id.ivGoalPreview);
        imagePlaceholderInDialog = view.findViewById(R.id.llImagePlaceholder);

        selectedImageUri = null;
        AlertDialog dialog = builder.create();

        cvSelectImage.setOnClickListener(v -> {
            goalEditingPhoto = null; // We are adding a new goal
            mGetContent.launch("image/*");
        });
        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnSave.setOnClickListener(v -> {
            String title = etGoalTitle.getText().toString();
            String amountStr = etGoalAmount.getText().toString();
            if (title.isEmpty() || amountStr.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            String savedImageUriString = null;
            if (selectedImageUri != null) {
                savedImageUriString = copyImageToInternalStorage(selectedImageUri);
            }

            SavingGoal newGoal = new SavingGoal(title, Double.parseDouble(amountStr), savedImageUriString);
            goalList.add(newGoal);
            goalAdapter.notifyItemInserted(goalList.size() - 1);
            updateGoalSpinner();
            saveData();
            dialog.dismiss();
        });
        dialog.show();
    }

    private String copyImageToInternalStorage(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            String fileName = "goal_image_" + UUID.randomUUID().toString() + ".jpg";
            File file = new File(getFilesDir(), fileName);
            OutputStream outputStream = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int length;
            while (inputStream != null && (length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
            outputStream.close();
            if (inputStream != null) inputStream.close();
            return Uri.fromFile(file).toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void showAllGoalsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("All Savings Goals");
        
        if (goalList.isEmpty()) {
            builder.setMessage("No goals created yet.");
            builder.setPositiveButton("Close", null);
        } else {
            String[] goals = new String[goalList.size()];
            for (int i = 0; i < goalList.size(); i++) {
                SavingGoal g = goalList.get(i);
                goals[i] = String.format(Locale.getDefault(), "%s: %s%.2f / %s%.2f", g.getTitle(), currencySymbol, g.getCurrentAmount(), currencySymbol, g.getTargetAmount());
            }
            builder.setItems(goals, (d, which) -> onGoalLongClick(goalList.get(which), which));
            builder.setPositiveButton("Close", null);
            builder.setNeutralButton("Add New", (d, w) -> showAddGoalDialog());
        }
        builder.show();
    }

    private void showDeleteConfirmation(SavingGoal goal) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Goal")
                .setMessage("Are you sure you want to delete '" + goal.getTitle() + "'? This will also remove its balance from your total.")
                .setPositiveButton("Delete", (d, w) -> {
                    totalBalance -= goal.getCurrentAmount();
                    goalList.remove(goal);
                    goalAdapter.notifyDataSetChanged();
                    updateGoalSpinner();
                    updateUI();
                    saveData();
                    Toast.makeText(this, "Goal deleted", Toast.LENGTH_SHORT).show();
                    if (goalList.isEmpty()) showInitialGoalPrompt();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onGoalLongClick(SavingGoal goal, int position) {
        String[] options = {"Change Photo", "Delete Goal"};
        new AlertDialog.Builder(this)
                .setTitle(goal.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        // Change Photo
                        goalEditingPhoto = goal;
                        mGetContent.launch("image/*");
                    } else {
                        // Delete Goal
                        showDeleteConfirmation(goal);
                    }
                })
                .show();
    }

    private void updateUI() {
        tvTotal.setText(String.format(Locale.getDefault(), "%s%.2f", currencySymbol, totalBalance));
        tilAmount.setHint("Amount (" + currencySymbol + ")");
    }

    private void saveData() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        
        editor.putString(KEY_GOALS, gson.toJson(goalList));
        editor.putString(KEY_TRANSACTIONS, gson.toJson(transactionList));
        editor.putLong(KEY_TOTAL, Double.doubleToRawLongBits(totalBalance));
        editor.putString(KEY_CURRENCY, currencySymbol);
        editor.apply();
    }

    private void loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        Gson gson = new Gson();
        
        String goalsJson = sharedPreferences.getString(KEY_GOALS, null);
        String transJson = sharedPreferences.getString(KEY_TRANSACTIONS, null);
        totalBalance = Double.longBitsToDouble(sharedPreferences.getLong(KEY_TOTAL, 0));
        currencySymbol = sharedPreferences.getString(KEY_CURRENCY, "₱");

        Type goalType = new TypeToken<ArrayList<SavingGoal>>() {}.getType();
        Type transType = new TypeToken<ArrayList<SavingsEntry>>() {}.getType();

        if (goalsJson != null) goalList = gson.fromJson(goalsJson, goalType);
        if (transJson != null) transactionList = gson.fromJson(transJson, transType);
    }
}
