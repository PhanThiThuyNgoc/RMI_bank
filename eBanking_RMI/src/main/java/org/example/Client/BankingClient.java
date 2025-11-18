package org.example.Client;

import org.example.Server.BankingService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class BankingClient extends JFrame {
    private BankingService bankingService;
    private ClientCallbackImpl callback;
    private String currentAccount;
    
    private JTextField txtSoBien;
    private JTextField txtTaiKhoanGui;
    private JTextField txtTaiKhoanNhan;
    private JTextField txtNoiDung;
    private JTextArea txtHistory;
    private JButton btnVanTin;
    private JButton btnNapTien;
    private JButton btnRutTien;
    private JButton btnChuyenKhoan;
    
    public BankingClient() {
        setTitle("eBanking Client");
        setSize(600, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        
        initComponents();
        connectToServer();
        
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });
    }
    
    private void initComponents() {
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel topPanel = new JPanel();
        topPanel.setLayout(new BorderLayout(10, 0));
        
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new GridLayout(4, 2, 5, 5));
        
        inputPanel.add(new JLabel("Số tiền:"));
        txtSoBien = new JTextField();
        inputPanel.add(txtSoBien);
        
        inputPanel.add(new JLabel("Tài khoản gởi:"));
        txtTaiKhoanGui = new JTextField();
        inputPanel.add(txtTaiKhoanGui);
        
        inputPanel.add(new JLabel("Tài khoản nhận:"));
        txtTaiKhoanNhan = new JTextField();
        inputPanel.add(txtTaiKhoanNhan);
        
        inputPanel.add(new JLabel("Nội dung chuyển:"));
        txtNoiDung = new JTextField();
        inputPanel.add(txtNoiDung);
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(4, 1, 5, 5));
        
        btnVanTin = new JButton("Vấn tin");
        btnNapTien = new JButton("Nạp tiền");
        btnRutTien = new JButton("Rút tiền");
        btnChuyenKhoan = new JButton("Chuyển khoản");
        
        buttonPanel.add(btnVanTin);
        buttonPanel.add(btnNapTien);
        buttonPanel.add(btnRutTien);
        buttonPanel.add(btnChuyenKhoan);
        
        topPanel.add(inputPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.EAST);
        
        JPanel historyPanel = new JPanel();
        historyPanel.setLayout(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Lịch sử giao dịch"));
        
        txtHistory = new JTextArea();
        txtHistory.setEditable(false);
        txtHistory.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(txtHistory);
        scrollPane.setPreferredSize(new Dimension(580, 300));
        historyPanel.add(scrollPane, BorderLayout.CENTER);
        
        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(historyPanel, BorderLayout.CENTER);
        
        add(mainPanel);
        
        btnVanTin.addActionListener(e -> handleVanTin());
        btnNapTien.addActionListener(e -> handleNapTien());
        btnRutTien.addActionListener(e -> handleRutTien());
        btnChuyenKhoan.addActionListener(e -> handleChuyenKhoan());
    }
    
    private void connectToServer() {
        try {
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            bankingService = (BankingService) registry.lookup("BankingService");
            
            String account = JOptionPane.showInputDialog(this, "Nhập số tài khoản:", "Đăng nhập", JOptionPane.QUESTION_MESSAGE);
            if (account != null && !account.trim().isEmpty()) {
                callback = new ClientCallbackImpl(this);
                bankingService.login(account, callback);
                currentAccount = account;
                txtTaiKhoanGui.setText(account);
                
                double balance = bankingService.checkBalance(account);
                String message = balance == 0 ? 
                    "Đăng nhập thành công! Tài khoản mới được tạo với số dư: 0" : 
                    "Đăng nhập thành công! Số dư hiện tại: " + balance;
                JOptionPane.showMessageDialog(this, message, "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                handleVanTin();
            } else {
                System.exit(0);
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Không thể kết nối đến server!\n" + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            System.exit(0);
        }
    }
    
    private void handleVanTin() {
        try {
            String account = txtTaiKhoanGui.getText().trim();
            if (account.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập tài khoản!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            String history = bankingService.getAccountHistory(account);
            txtHistory.setText(history);
        } catch (RemoteException e) {
            JOptionPane.showMessageDialog(this, "Lỗi khi vấn tin: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void handleNapTien() {
        try {
            String account = txtTaiKhoanGui.getText().trim();
            String soBienStr = txtSoBien.getText().trim();
            
            if (account.isEmpty() || soBienStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            double amount = Double.parseDouble(soBienStr);
            if (bankingService.deposit(account, amount)) {
                JOptionPane.showMessageDialog(this, "Nạp tiền thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                handleVanTin();
                txtSoBien.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Nạp tiền thất bại!", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Số biên không hợp lệ!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        } catch (RemoteException e) {
            JOptionPane.showMessageDialog(this, "Lỗi khi nạp tiền: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void handleRutTien() {
        try {
            String account = txtTaiKhoanGui.getText().trim();
            String soBienStr = txtSoBien.getText().trim();
            
            if (account.isEmpty() || soBienStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            double amount = Double.parseDouble(soBienStr);
            if (bankingService.withdraw(account, amount)) {
                JOptionPane.showMessageDialog(this, "Rút tiền thành công!", "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                handleVanTin();
                txtSoBien.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Rút tiền thất bại! Số dư không đủ.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Số biên không hợp lệ!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        } catch (RemoteException e) {
            JOptionPane.showMessageDialog(this, "Lỗi khi rút tiền: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void handleChuyenKhoan() {
        try {
            String fromAccount = txtTaiKhoanGui.getText().trim();
            String toAccount = txtTaiKhoanNhan.getText().trim();
            String soBienStr = txtSoBien.getText().trim();
            String content = txtNoiDung.getText().trim();
            
            if (fromAccount.isEmpty() || toAccount.isEmpty() || soBienStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập đầy đủ thông tin!", "Thông báo", JOptionPane.WARNING_MESSAGE);
                return;
            }
            
            if (fromAccount.equals(toAccount)) {
                JOptionPane.showMessageDialog(this, "Không thể chuyển tiền cho chính mình!", "Lỗi", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            double amount = Double.parseDouble(soBienStr);
            if (bankingService.transfer(fromAccount, toAccount, amount, content)) {
                txtSoBien.setText("");
                txtTaiKhoanNhan.setText("");
                txtNoiDung.setText("");
            } else {
                JOptionPane.showMessageDialog(this, "Chuyển khoản thất bại! Kiểm tra số dư hoặc tài khoản.", "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Số biên không hợp lệ!", "Lỗi", JOptionPane.ERROR_MESSAGE);
        } catch (RemoteException e) {
            JOptionPane.showMessageDialog(this, "Lỗi khi chuyển khoản: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    public void showReceivedNotification(String fromAccount, double amount, String content) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, 
                "💰 Bạn nhận được " + amount + " từ TK: " + fromAccount + "\nNội dung: " + content,
                "Thông báo nhận tiền", 
                JOptionPane.INFORMATION_MESSAGE);
            handleVanTin();
        });
    }
    
    public void showSentNotification(String toAccount, double amount, String content) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this, 
                "✅ Chuyển khoản thành công!\nSố tiền: " + amount + "\nĐến TK: " + toAccount + "\nNội dung: " + content,
                "Thông báo chuyển tiền", 
                JOptionPane.INFORMATION_MESSAGE);
            handleVanTin();
        });
    }
    
    private void disconnect() {
        try {
            if (bankingService != null && currentAccount != null) {
                bankingService.logout(currentAccount);
            }
            if (callback != null) {
                UnicastRemoteObject.unexportObject(callback, true);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            BankingClient client = new BankingClient();
            client.setVisible(true);
        });
    }
}

class ClientCallbackImpl extends UnicastRemoteObject implements ClientCallback {
    private BankingClient client;
    
    protected ClientCallbackImpl(BankingClient client) throws RemoteException {
        super();
        this.client = client;
    }
    
    @Override
    public void notifyTransferReceived(String fromAccount, double amount, String content) throws RemoteException {
        client.showReceivedNotification(fromAccount, amount, content);
    }
    
    @Override
    public void notifyTransferSuccess(String toAccount, double amount, String content) throws RemoteException {
        client.showSentNotification(toAccount, amount, content);
    }
}
