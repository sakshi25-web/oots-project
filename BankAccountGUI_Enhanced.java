 import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/**
 * Enhanced single-file GUI Bank Account application.
 * Features added:
 * - Multiple accounts (select from combo box)
 * - PIN protection (simple 4-digit PIN when selecting account)
 * - Transaction timestamps
 * - Persist accounts to disk (serialization to accounts.dat)
 * - Export transaction history to CSV
 * - Delete account
 * - Simple search/filter for transactions
 *
 * Save as BankAccountGUI_Enhanced.java
 */

class BankAccount implements Serializable {
    private static final long serialVersionUID = 1L;

    private String accountNumber;
    private String holderName;
    private double balance;
    private List<String> transactions; // with timestamps
    private String pin; // simple PIN stored in plain text for demo only

    private static final double MINIMUM_BALANCE = 100.0;

    public BankAccount(String accountNumber, String holderName, double balance, String pin) {
        this.accountNumber = accountNumber;
        this.holderName = holderName;
        this.balance = balance;
        this.pin = pin;
        this.transactions = new ArrayList<>();
        transactions.add(timestamp() + " | Account created with balance: " + fmt(balance));
    }

    public String deposit(double amount) {
        if (amount > 0) {
            balance += amount;
            String msg = timestamp() + " | Deposited: " + fmt(amount) + " | New Balance: " + fmt(balance);
            transactions.add(msg);
            return "Deposit successful. " + msg;
        } else {
            return "Invalid deposit amount!";
        }
    }

    public String withdraw(double amount) {
        if (amount <= 0) return "Invalid withdrawal amount!";
        if (balance - amount >= MINIMUM_BALANCE) {
            balance -= amount;
            String msg = timestamp() + " | Withdrawn: " + fmt(amount) + " | New Balance: " + fmt(balance);
            transactions.add(msg);
            return "Withdrawal successful. " + msg;
        } else {
            return "Withdrawal denied! Minimum balance of " + fmt(MINIMUM_BALANCE) + " must be maintained.";
        }
    }

    public String getAccountNumber() { return accountNumber; }
    public String getHolderName() { return holderName; }
    public double getBalance() { return balance; }
    public List<String> getTransactions() { return transactions; }
    public String getPin() { return pin; }

    public String balanceStatus() {
        if (balance > MINIMUM_BALANCE) return "Your account has sufficient balance.";
        if (balance == MINIMUM_BALANCE) return "Your account is at the minimum balance.";
        if (balance > 0) return "Warning: Your account is below minimum balance!";
        if (balance == 0) return "Your account balance is zero.";
        return "Your account is overdrawn!";
    }

    private static String fmt(double v) {
        return NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(v);
    }

    private static String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}

public class BankAccountGUI_Enhanced extends JFrame {
    private JPanel contentPane;

    // Account creation fields
    private JTextField txtAccNum;
    private JTextField txtHolderName;
    private JTextField txtInitialBalance;
    private JPasswordField txtPin;
    private JButton btnCreateAccount;

    // Account selection
    private JComboBox<String> comboAccounts;
    private JButton btnLoadAccount;
    private JButton btnDeleteAccount;

    // Account action fields
    private JLabel lblAccountInfo;
    private JLabel lblBalance;
    private JTextField txtDepositAmount;
    private JButton btnDeposit;
    private JTextField txtWithdrawAmount;
    private JButton btnWithdraw;
    private JTextArea txaTransactions;
    private JButton btnRefreshBalance;
    private JButton btnExportCSV;
    private JTextField txtSearch;
    private JButton btnSearch;

    private Map<String, BankAccount> accounts; // key: accountNumber
    private BankAccount currentAccount;
    private static final String DATA_FILE = "accounts.dat";

    public BankAccountGUI_Enhanced() {
        setTitle("Bank Account - Enhanced GUI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        contentPane = new JPanel(new BorderLayout(10, 10));
        contentPane.setBorder(new EmptyBorder(10, 10, 10, 10));
        setContentPane(contentPane);

        // Load accounts from disk
        accounts = loadAccounts();

        // Top: Account creation & selection
        contentPane.add(buildTopPanel(), BorderLayout.NORTH);

        // Center: Transactions area
        contentPane.add(buildTransactionsPanel(), BorderLayout.CENTER);

        // Right: Actions panel (deposit/withdraw/balance/export)
        contentPane.add(buildActionsPanel(), BorderLayout.EAST);

        // Bottom: footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnExit = new JButton("Exit");
        btnExit.addActionListener(e -> onExit());
        footer.add(btnExit);
        contentPane.add(footer, BorderLayout.SOUTH);

        updateAccountCombo();
        updateUIForNoAccount();
    }

    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new BorderLayout(10, 10));

        // Create account panel
        JPanel create = new JPanel(new GridBagLayout());
        create.setBorder(BorderFactory.createTitledBorder("Create Account"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);

        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.EAST;
        create.add(new JLabel("Account Number:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL;
        txtAccNum = new JTextField(12);
        create.add(txtAccNum, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.fill = GridBagConstraints.NONE; gbc.anchor = GridBagConstraints.EAST;
        create.add(new JLabel("Holder Name:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        txtHolderName = new JTextField(12);
        create.add(txtHolderName, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST;
        create.add(new JLabel("Initial Balance (₹):"), gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.fill = GridBagConstraints.HORIZONTAL;
        txtInitialBalance = new JTextField(12);
        create.add(txtInitialBalance, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.anchor = GridBagConstraints.EAST;
        create.add(new JLabel("4-digit PIN:"), gbc);
        gbc.gridx = 1; gbc.gridy = 3; gbc.fill = GridBagConstraints.HORIZONTAL;
        txtPin = new JPasswordField(12);
        create.add(txtPin, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 2; gbc.anchor = GridBagConstraints.CENTER;
        btnCreateAccount = new JButton("Create Account");
        btnCreateAccount.addActionListener(e -> onCreateAccount());
        create.add(btnCreateAccount, gbc);

        top.add(create, BorderLayout.WEST);

        // Account selection panel
        JPanel select = new JPanel();
        select.setBorder(BorderFactory.createTitledBorder("Accounts"));
        select.setLayout(new BoxLayout(select, BoxLayout.Y_AXIS));
        comboAccounts = new JComboBox<>();
        comboAccounts.setMaximumSize(new Dimension(220, 30));
        select.add(comboAccounts);
        select.add(Box.createVerticalStrut(6));

        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnLoadAccount = new JButton("Load (Login)");
        btnLoadAccount.addActionListener(e -> onLoadAccount());
        row.add(btnLoadAccount);
        btnDeleteAccount = new JButton("Delete");
        btnDeleteAccount.addActionListener(e -> onDeleteAccount());
        row.add(btnDeleteAccount);
        select.add(row);

        top.add(select, BorderLayout.EAST);

        return top;
    }

    private JScrollPane buildTransactionsPanel() {
        JPanel p = new JPanel(new BorderLayout(6, 6));
        p.setBorder(BorderFactory.createTitledBorder("Account & Transactions"));

        lblAccountInfo = new JLabel("<no account loaded>");
        lblAccountInfo.setFont(lblAccountInfo.getFont().deriveFont(Font.PLAIN, 14f));
        p.add(lblAccountInfo, BorderLayout.NORTH);

        txaTransactions = new JTextArea();
        txaTransactions.setEditable(false);
        txaTransactions.setLineWrap(true);
        txaTransactions.setWrapStyleWord(true);
        JScrollPane sp = new JScrollPane(txaTransactions, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        p.add(sp, BorderLayout.CENTER);

        // Search bar
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT));
        search.add(new JLabel("Search:"));
        txtSearch = new JTextField(20);
        search.add(txtSearch);
        btnSearch = new JButton("Filter");
        btnSearch.addActionListener(e -> onSearch());
        search.add(btnSearch);
        JButton btnClear = new JButton("Clear");
        btnClear.addActionListener(e -> { txtSearch.setText(""); refreshTransactionArea(); });
        search.add(btnClear);
        p.add(search, BorderLayout.SOUTH);

        JScrollPane outer = new JScrollPane();
        outer.setViewportView(p);
        outer.setBorder(null);
        return outer;
    }

    private JPanel buildActionsPanel() {
        JPanel p = new JPanel();
        p.setPreferredSize(new Dimension(320, 0));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder("Actions"));

        lblBalance = new JLabel("Balance: -");
        lblBalance.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblBalance.setFont(lblBalance.getFont().deriveFont(Font.BOLD, 16f));
        p.add(lblBalance);
        p.add(Box.createVerticalStrut(10));

        btnRefreshBalance = new JButton("Check Balance");
        btnRefreshBalance.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRefreshBalance.addActionListener(e -> onCheckBalance());
        p.add(btnRefreshBalance);
        p.add(Box.createVerticalStrut(10));

        // Deposit
        JPanel depPanel = new JPanel();
        depPanel.setBorder(BorderFactory.createTitledBorder("Deposit"));
        depPanel.setLayout(new FlowLayout());
        txtDepositAmount = new JTextField(10);
        btnDeposit = new JButton("Deposit");
        btnDeposit.addActionListener(e -> onDeposit());
        depPanel.add(new JLabel("Amount: ₹"));
        depPanel.add(txtDepositAmount);
        depPanel.add(btnDeposit);
        depPanel.setMaximumSize(new Dimension(300, 80));
        p.add(depPanel);
        p.add(Box.createVerticalStrut(10));

        // Withdraw
        JPanel wdPanel = new JPanel();
        wdPanel.setBorder(BorderFactory.createTitledBorder("Withdraw"));
        wdPanel.setLayout(new FlowLayout());
        txtWithdrawAmount = new JTextField(10);
        btnWithdraw = new JButton("Withdraw");
        btnWithdraw.addActionListener(e -> onWithdraw());
        wdPanel.add(new JLabel("Amount: ₹"));
        wdPanel.add(txtWithdrawAmount);
        wdPanel.add(btnWithdraw);
        wdPanel.setMaximumSize(new Dimension(300, 80));
        p.add(wdPanel);
        p.add(Box.createVerticalStrut(10));

        btnExportCSV = new JButton("Export Transactions to CSV");
        btnExportCSV.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnExportCSV.addActionListener(e -> onExportCSV());
        p.add(btnExportCSV);
        p.add(Box.createVerticalStrut(10));

        return p;
    }

    private void onCreateAccount() {
        String acc = txtAccNum.getText().trim();
        String holder = txtHolderName.getText().trim();
        String balText = txtInitialBalance.getText().trim();
        String pinText = new String(txtPin.getPassword()).trim();

        if (acc.isEmpty() || holder.isEmpty() || balText.isEmpty() || pinText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill all fields to create an account.", "Missing Data", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!pinText.matches("\\d{4}")) {
            JOptionPane.showMessageDialog(this, "PIN must be exactly 4 digits.", "Invalid PIN", JOptionPane.ERROR_MESSAGE);
            return;
        }

        double bal;
        try {
            bal = Double.parseDouble(balText);
            if (bal < 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Initial balance must be a non-negative number.", "Invalid Balance", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (accounts.containsKey(acc)) {
            JOptionPane.showMessageDialog(this, "Account number already exists.", "Duplicate Account", JOptionPane.ERROR_MESSAGE);
            return;
        }

        BankAccount account = new BankAccount(acc, holder, bal, pinText);
        accounts.put(acc, account);
        saveAccounts();
        updateAccountCombo();
        JOptionPane.showMessageDialog(this, "Account created successfully for " + holder + "!", "Success", JOptionPane.INFORMATION_MESSAGE);

        txtAccNum.setText(""); txtHolderName.setText(""); txtInitialBalance.setText(""); txtPin.setText("");
    }

    private void onLoadAccount() {
        String acc = (String) comboAccounts.getSelectedItem();
        if (acc == null) {
            JOptionPane.showMessageDialog(this, "No account selected.", "Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        BankAccount a = accounts.get(acc);
        // Ask for PIN
        String pin = JOptionPane.showInputDialog(this, "Enter 4-digit PIN for account " + acc + ":", "PIN Required", JOptionPane.PLAIN_MESSAGE);
        if (pin == null) return; // canceled
        if (!pin.equals(a.getPin())) {
            JOptionPane.showMessageDialog(this, "Incorrect PIN.", "Access Denied", JOptionPane.ERROR_MESSAGE);
            return;
        }

        currentAccount = a;
        updateUIForAccountCreated();
    }

    private void onDeleteAccount() {
        String acc = (String) comboAccounts.getSelectedItem();
        if (acc == null) { JOptionPane.showMessageDialog(this, "No account selected.", "Error", JOptionPane.WARNING_MESSAGE); return; }
        int r = JOptionPane.showConfirmDialog(this, "Delete account " + acc + "? This cannot be undone.", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (r != JOptionPane.YES_OPTION) return;
        accounts.remove(acc);
        saveAccounts();
        updateAccountCombo();
        if (currentAccount != null && acc.equals(currentAccount.getAccountNumber())) {
            currentAccount = null;
            updateUIForNoAccount();
        }
    }

    private void onDeposit() {
        if (currentAccount == null) { JOptionPane.showMessageDialog(this, "Load an account first.", "No Account", JOptionPane.WARNING_MESSAGE); return; }
        String amtText = txtDepositAmount.getText().trim();
        double amt;
        try { amt = Double.parseDouble(amtText); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Please enter a valid deposit amount.", "Invalid Amount", JOptionPane.ERROR_MESSAGE); return; }
        String result = currentAccount.deposit(amt);
        JOptionPane.showMessageDialog(this, result, "Deposit", JOptionPane.INFORMATION_MESSAGE);
        txtDepositAmount.setText("");
        refreshTransactionArea();
        refreshBalanceLabel();
        saveAccounts();
    }

    private void onWithdraw() {
        if (currentAccount == null) { JOptionPane.showMessageDialog(this, "Load an account first.", "No Account", JOptionPane.WARNING_MESSAGE); return; }
        String amtText = txtWithdrawAmount.getText().trim();
        double amt;
        try { amt = Double.parseDouble(amtText); } catch (NumberFormatException ex) { JOptionPane.showMessageDialog(this, "Please enter a valid withdrawal amount.", "Invalid Amount", JOptionPane.ERROR_MESSAGE); return; }
        String result = currentAccount.withdraw(amt);
        JOptionPane.showMessageDialog(this, result, "Withdraw", JOptionPane.INFORMATION_MESSAGE);
        txtWithdrawAmount.setText("");
        refreshTransactionArea();
        refreshBalanceLabel();
        saveAccounts();
    }

    private void onCheckBalance() {
        if (currentAccount == null) { JOptionPane.showMessageDialog(this, "Load an account first.", "No Account", JOptionPane.WARNING_MESSAGE); return; }
        String info = "Holder: " + currentAccount.getHolderName() + "\n" +
                "Account No: " + currentAccount.getAccountNumber() + "\n" +
                "Balance: " + NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(currentAccount.getBalance()) + "\n" +
                currentAccount.balanceStatus();
        JOptionPane.showMessageDialog(this, info, "Balance Info", JOptionPane.INFORMATION_MESSAGE);
        refreshBalanceLabel();
    }

    private void onExportCSV() {
        if (currentAccount == null) { JOptionPane.showMessageDialog(this, "Load an account first.", "No Account", JOptionPane.WARNING_MESSAGE); return; }
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(currentAccount.getAccountNumber() + "_transactions.csv"));
        int r = fc.showSaveDialog(this);
        if (r != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        try (PrintWriter pw = new PrintWriter(new FileWriter(f))) {
            pw.println("timestamp,details");
            for (String t : currentAccount.getTransactions()) {
                int sep = t.indexOf("| ");
                String time = t.substring(0, sep).trim();
                String detail = t.substring(sep + 2).replace(',', ' ');
                pw.println(time + "," + detail);
            }
            JOptionPane.showMessageDialog(this, "Exported to " + f.getAbsolutePath(), "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to export: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onSearch() {
        if (currentAccount == null) { JOptionPane.showMessageDialog(this, "Load an account first.", "No Account", JOptionPane.WARNING_MESSAGE); return; }
        String q = txtSearch.getText().trim().toLowerCase();
        if (q.isEmpty()) { refreshTransactionArea(); return; }
        StringBuilder sb = new StringBuilder();
        for (String t : currentAccount.getTransactions()) {
            if (t.toLowerCase().contains(q)) sb.append(t).append("\n");
        }
        txaTransactions.setText(sb.toString());
    }

    private void updateAccountCombo() {
        comboAccounts.removeAllItems();
        List<String> keys = new ArrayList<>(accounts.keySet());
        Collections.sort(keys);
        for (String k : keys) comboAccounts.addItem(k);
    }

    private void refreshTransactionArea() {
        if (currentAccount == null) { txaTransactions.setText(""); return; }
        StringBuilder sb = new StringBuilder();
        for (String t : currentAccount.getTransactions()) sb.append(t).append("\n");
        txaTransactions.setText(sb.toString());
        txaTransactions.setCaretPosition(txaTransactions.getDocument().getLength());
    }

    private void refreshBalanceLabel() {
        if (currentAccount == null) { lblBalance.setText("Balance: -"); lblAccountInfo.setText("<no account loaded>"); }
        else {
            lblBalance.setText("Balance: " + NumberFormat.getCurrencyInstance(new Locale("en", "IN")).format(currentAccount.getBalance()));
            lblAccountInfo.setText("Account Holder: " + escape(currentAccount.getHolderName()) + "    Account No: " + escape(currentAccount.getAccountNumber()));
        }
    }

    private void updateUIForNoAccount() {
        btnDeposit.setEnabled(false);
        btnWithdraw.setEnabled(false);
        btnRefreshBalance.setEnabled(false);
        txtDepositAmount.setEnabled(false);
        txtWithdrawAmount.setEnabled(false);
        btnExportCSV.setEnabled(false);
        txaTransactions.setText("No transactions yet. Load or create an account to begin.");
        lblBalance.setText("Balance: -");
        lblAccountInfo.setText("<no account loaded>");
    }

    private void updateUIForAccountCreated() {
        // enable actions
        btnDeposit.setEnabled(true);
        btnWithdraw.setEnabled(true);
        btnRefreshBalance.setEnabled(true);
        txtDepositAmount.setEnabled(true);
        txtWithdrawAmount.setEnabled(true);
        btnExportCSV.setEnabled(true);
        refreshTransactionArea();
        refreshBalanceLabel();
    }

    private void saveAccounts() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(accounts);
        } catch (IOException ex) {
            // show a non-intrusive message
            System.err.println("Failed to save accounts: " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, BankAccount> loadAccounts() {
        if (!Files.exists(Paths.get(DATA_FILE))) return new HashMap<>();
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(DATA_FILE))) {
            Object obj = ois.readObject();
            if (obj instanceof Map) return (Map<String, BankAccount>) obj;
        } catch (Exception ex) {
            System.err.println("Failed to load accounts: " + ex.getMessage());
        }
        return new HashMap<>();
    }

    private void onExit() {
        saveAccounts();
        System.exit(0);
    }

    // Simple helper
    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
            BankAccountGUI_Enhanced frame = new BankAccountGUI_Enhanced();
            frame.setVisible(true);
        });
    }
}
 
