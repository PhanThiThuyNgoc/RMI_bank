# Hệ thống eBanking với Java RMI

## Tổng quan dự án

Dự án này là một hệ thống ngân hàng điện tử đơn giản sử dụng công nghệ **Java RMI (Remote Method Invocation)** để giao tiếp giữa client và server. Hệ thống cho phép người dùng thực hiện các giao dịch cơ bản như vấn tin tài khoản, nạp tiền, rút tiền và chuyển khoản với giao diện đồ họa Swing.

## Tính năng nổi bật

### 1. Tự động tạo tài khoản mới
- Khi đăng nhập với số tài khoản chưa tồn tại, hệ thống sẽ **tự động tạo tài khoản mới** với số dư ban đầu là 0
- Không cần đăng ký trước, chỉ cần nhập số tài khoản bất kỳ
- Tài khoản mới được lưu ngay vào file `accounts.json`

### 2. Giao diện người dùng được cải tiến
- **Layout mới**: 4 buttons (Vấn tin, Nạp tiền, Rút tiền, Chuyển khoản) được đặt bên phải các ô input để tiết kiệm không gian
- **Lịch sử giao dịch mở rộng**: Box hiển thị lịch sử chiếm nhiều không gian hơn (300px chiều cao) để xem nhiều giao dịch cùng lúc
- **Kích thước cửa sổ**: Tăng lên 600x550px để hiển thị đầy đủ thông tin

### 3. Real-time bidirectional notification với Callback
- **Client nhận (B)** nhận thông báo ngay lập tức khi có người chuyển tiền vào tài khoản
- **Client gửi (A)** nhận xác nhận callback khi chuyển khoản thành công
- Cả 2 client đều tự động refresh số dư và lịch sử
- Không cần F5 hay polling
- Hiển thị popup notification với icon và thông tin đầy đủ

## Công nghệ sử dụng

- **Java RMI (Remote Method Invocation)**: Công nghệ giao tiếp từ xa giữa client-server
- **Java Swing**: Thư viện GUI để xây dựng giao diện người dùng
- **Gson**: Thư viện JSON của Google để lưu trữ và đọc dữ liệu tài khoản
- **Java Serialization**: Để truyền đối tượng qua mạng

## Cấu trúc dự án

```
MophongEBanking_RMI/
│
├── BankingService.java      # Interface RMI chính của server
├── ClientCallback.java      # Interface callback cho thông báo
├── Account.java             # Model class cho tài khoản
├── BankingServer.java       # Server implementation
├── BankingClient.java       # Client GUI với Swing
└── accounts.json            # File lưu trữ dữ liệu tài khoản
```

---

## Chi tiết từng file

### 1. BankingService.java - Interface RMI Server

**Chức năng**: Định nghĩa các phương thức từ xa mà client có thể gọi đến server.

**Cấu trúc**:
```java
public interface BankingService extends Remote
```

**Các phương thức**:

#### `boolean login(String accountNumber, ClientCallback callback)`
- **Mục đích**: Đăng nhập vào hệ thống, đăng ký callback và tự động tạo tài khoản nếu chưa tồn tại
- **Tham số**: 
  - `accountNumber`: Số tài khoản
  - `callback`: Đối tượng callback để server gọi lại khi có chuyển khoản
- **Trả về**: `true` (luôn thành công vì tự động tạo tài khoản mới nếu chưa có)
- **Throws**: `RemoteException` - Lỗi khi giao tiếp từ xa
- **Tính năng mới**: Nếu tài khoản không tồn tại, server sẽ tự động tạo với số dư ban đầu là 0

#### `double checkBalance(String accountNumber)`
- **Mục đích**: Kiểm tra số dư tài khoản
- **Tham số**: `accountNumber` - Số tài khoản cần kiểm tra
- **Trả về**: Số dư hiện tại, -1 nếu không tìm thấy tài khoản

#### `boolean deposit(String accountNumber, double amount)`
- **Mục đích**: Nạp tiền vào tài khoản
- **Tham số**: 
  - `accountNumber`: Số tài khoản
  - `amount`: Số tiền nạp
- **Trả về**: `true` nếu thành công, `false` nếu thất bại

#### `boolean withdraw(String accountNumber, double amount)`
- **Mục đích**: Rút tiền từ tài khoản
- **Tham số**: 
  - `accountNumber`: Số tài khoản
  - `amount`: Số tiền rút
- **Trả về**: `true` nếu thành công (đủ số dư), `false` nếu thất bại

#### `boolean transfer(String fromAccount, String toAccount, double amount, String content)`
- **Mục đích**: Chuyển tiền giữa hai tài khoản
- **Tham số**: 
  - `fromAccount`: Tài khoản gửi
  - `toAccount`: Tài khoản nhận
  - `amount`: Số tiền chuyển
  - `content`: Nội dung chuyển khoản
- **Trả về**: `true` nếu chuyển khoản thành công

#### `String getAccountHistory(String accountNumber)`
- **Mục đích**: Lấy lịch sử giao dịch của tài khoản
- **Trả về**: Chuỗi chứa lịch sử giao dịch

#### `void logout(String accountNumber)`
- **Mục đích**: Đăng xuất và hủy đăng ký callback

**Giải thích mã quan trọng**:
```java
public interface BankingService extends Remote {
    // Kế thừa Remote để có thể gọi từ xa qua RMI
    // Tất cả phương thức phải throws RemoteException
}
```

---

### 2. ClientCallback.java - Interface Callback

**Chức năng**: Định nghĩa phương thức callback để server có thể thông báo ngược lại cho client.

**Cấu trúc**:
```java
public interface ClientCallback extends Remote {
    void notifyTransferReceived(String fromAccount, double amount, String content) throws RemoteException;
    void notifyTransferSuccess(String toAccount, double amount, String content) throws RemoteException;
}
```

**Các phương thức**:

#### `void notifyTransferReceived(String fromAccount, double amount, String content)`
- **Mục đích**: Server gọi phương thức này để thông báo cho **người nhận** (Client B) khi có tiền chuyển đến
- **Tham số**:
  - `fromAccount`: Tài khoản người gửi
  - `amount`: Số tiền nhận được
  - `content`: Nội dung chuyển khoản
- **Hành động**: Hiển thị popup notification và tự động refresh số dư

#### `void notifyTransferSuccess(String toAccount, double amount, String content)`
- **Mục đích**: Server gọi phương thức này để thông báo cho **người gửi** (Client A) khi chuyển khoản thành công
- **Tham số**:
  - `toAccount`: Tài khoản người nhận
  - `amount`: Số tiền đã chuyển
  - `content`: Nội dung chuyển khoản
- **Hành động**: Hiển thị popup xác nhận giao dịch thành công và tự động refresh số dư

**Cơ chế hoạt động**:
- Client tạo một implementation của interface này
- Khi login, client gửi callback object cho server
- Server lưu callback này và gọi khi có giao dịch liên quan

---

### 3. Account.java - Model Class

**Chức năng**: Lưu trữ thông tin tài khoản và lịch sử giao dịch.

**Cấu trúc**:
```java
public class Account implements Serializable {
    private String accountNumber;    // Số tài khoản
    private double balance;          // Số dư
    private List<String> history;    // Lịch sử giao dịch
}
```

**Các thuộc tính**:

#### `accountNumber` (String)
- Số tài khoản duy nhất
- Dùng làm khóa để tra cứu trong Map

#### `balance` (double)
- Số dư hiện tại của tài khoản
- Cập nhật sau mỗi giao dịch

#### `history` (List<String>)
- Danh sách các giao dịch đã thực hiện
- Mỗi phần tử là một chuỗi mô tả giao dịch

**Các phương thức**:

#### Constructor
```java
public Account(String accountNumber, double balance) {
    this.accountNumber = accountNumber;
    this.balance = balance;
    this.history = new ArrayList<>();  // Khởi tạo danh sách rỗng
}
```

#### `void addHistory(String record)`
- Thêm một bản ghi vào lịch sử
- Được gọi sau mỗi giao dịch thành công

**Giải thích mã quan trọng**:
```java
implements Serializable
```
- Cho phép đối tượng được chuyển đổi thành byte stream
- Cần thiết để lưu vào file JSON và truyền qua mạng

---

### 4. BankingServer.java - Server Implementation

**Chức năng**: Triển khai logic nghiệp vụ, quản lý tài khoản, xử lý callback và lưu trữ dữ liệu.

**Cấu trúc class**:
```java
public class BankingServer extends UnicastRemoteObject implements BankingService
```

**Các thuộc tính chính**:

#### `Map<String, Account> accounts`
- Lưu trữ tất cả tài khoản trong bộ nhớ
- Key: Số tài khoản, Value: Đối tượng Account
- Truy cập nhanh O(1) với HashMap

#### `Map<String, ClientCallback> loggedInClients`
- Lưu trữ callback của các client đang đăng nhập
- Key: Số tài khoản, Value: Callback object
- Dùng để thông báo khi có chuyển khoản đến

#### `Gson gson`
- Đối tượng Gson để chuyển đổi giữa Java object và JSON
- Sử dụng `setPrettyPrinting()` để JSON dễ đọc

**Constructor**:
```java
protected BankingServer() throws RemoteException {
    super();  // Gọi constructor của UnicastRemoteObject
    this.accounts = new HashMap<>();
    this.loggedInClients = new HashMap<>();
    this.gson = new GsonBuilder().setPrettyPrinting().create();
    loadAccounts();  // Load dữ liệu từ file
}
```

**Các phương thức quan trọng**:

#### `void loadAccounts()`
- **Chức năng**: Đọc dữ liệu tài khoản từ file JSON
- **Quy trình**:
  1. Kiểm tra file tồn tại
  2. Đọc JSON và parse thành List<Account>
  3. Chuyển List thành Map để truy cập nhanh
  4. Nếu lỗi hoặc không có file, tạo tài khoản mặc định

**Giải thích mã**:
```java
Type accountListType = new TypeToken<ArrayList<Account>>(){}.getType();
List<Account> accountList = gson.fromJson(reader, accountListType);
```
- `TypeToken` giúp Gson biết kiểu generic (ArrayList<Account>)
- Cần thiết vì Java Type Erasure xóa thông tin generic tại runtime

#### `void saveAccounts()`
- **Chức năng**: Lưu tất cả tài khoản vào file JSON
- **Synchronized**: Tránh conflict khi nhiều client giao dịch đồng thời
- **Quy trình**:
  1. Chuyển Map thành List
  2. Serialize List thành JSON
  3. Ghi vào file

#### `boolean login(String accountNumber, ClientCallback callback)`
- **Chức năng**: Xác thực, tự động tạo tài khoản mới nếu chưa tồn tại, và đăng ký callback
- **Synchronized**: Bảo vệ accounts và loggedInClients Map
- **Quy trình**:
  1. Kiểm tra tài khoản có tồn tại không
  2. Nếu chưa tồn tại, tạo tài khoản mới với số dư 0
  3. Lưu tài khoản mới vào file JSON
  4. Đăng ký callback cho tài khoản
  5. Luôn trả về true

```java
if (!accounts.containsKey(accountNumber)) {
    Account newAccount = new Account(accountNumber, 0.0);
    accounts.put(accountNumber, newAccount);
    saveAccounts();  // Lưu ngay vào file
    System.out.println("Created new account: " + accountNumber);
}
loggedInClients.put(accountNumber, callback);  // Lưu callback
return true;
```

#### `boolean deposit(String accountNumber, double amount)`
- **Quy trình**:
  1. Kiểm tra tài khoản tồn tại và số tiền > 0
  2. Cộng số tiền vào balance
  3. Thêm bản ghi vào history
  4. Lưu vào file
```java
double newBalance = account.getBalance() + amount;
account.setBalance(newBalance);
account.addHistory("Đã nạp: " + amount + "    Số dư hiện tại: " + newBalance);
saveAccounts();
```

#### `boolean withdraw(String accountNumber, double amount)`
- **Điều kiện**: `balance >= amount` để tránh số dư âm
```java
if (account != null && amount > 0 && account.getBalance() >= amount) {
    // Thực hiện rút tiền
}
```

#### `boolean transfer(String fromAccount, String toAccount, double amount, String content)`
- **Quy trình phức tạp nhất**:
  1. Kiểm tra cả 2 tài khoản và số dư
  2. Lưu số dư gốc để có thể rollback nếu cần
  3. Trừ tiền từ tài khoản gửi
  4. Cộng tiền vào tài khoản nhận
  5. Cập nhật history cho cả 2 tài khoản (có thêm nội dung chuyển tiền)
  6. Lưu file
  7. **Gửi callback notification** cho cả người nhận (Client B) và người gửi (Client A)

**Cập nhật lịch sử với nội dung chuyển tiền**:
```java
String contentStr = (content == null || content.trim().isEmpty()) ? "Không có" : content;
from.addHistory("Đã chuyển: " + amount + " đến TK: " + toAccount + 
                "    Nội dung: " + contentStr + "    Số dư hiện tại: " + from.getBalance());
to.addHistory("Đã nhận: " + amount + "    Người chuyển: " + fromAccount + 
              "    Nội dung: " + contentStr);
```

**Callback mechanism - Phần quan trọng nhất (Bidirectional)**:

**1. Thông báo cho người nhận (Client B)**:
```java
ClientCallback toCallback = loggedInClients.get(toAccount);
if (toCallback != null) {
    try {
        toCallback.notifyTransferReceived(fromAccount, amount, contentStr);
        System.out.println("Notified receiver: " + toAccount);
    } catch (RemoteException e) {
        System.err.println("Failed to notify receiver: " + toAccount);
    }
}
```

**2. Thông báo cho người gửi (Client A)**:
```java
ClientCallback fromCallback = loggedInClients.get(fromAccount);
if (fromCallback != null) {
    try {
        fromCallback.notifyTransferSuccess(toAccount, amount, contentStr);
        System.out.println("Notified sender: " + fromAccount);
    } catch (RemoteException e) {
        System.err.println("Failed to notify sender: " + fromAccount);
    }
}
```

**Cơ chế hoạt động**:
- Lấy callback của cả người gửi và người nhận từ Map
- Gọi 2 phương thức callback khác nhau từ xa
- Client B nhận `notifyTransferReceived()` với thông tin người gửi
- Client A nhận `notifyTransferSuccess()` để xác nhận giao dịch thành công
- Cả 2 client đều tự động refresh số dư và hiển thị popup notification

#### `main(String[] args)`
- **Chức năng**: Khởi động RMI server
```java
BankingServer server = new BankingServer();
Registry registry = LocateRegistry.createRegistry(1099);
registry.rebind("BankingService", server);
```
- `createRegistry(1099)`: Tạo RMI registry trên port 1099
- `rebind("BankingService", server)`: Đăng ký service với tên "BankingService"
- Client sẽ lookup với tên này để kết nối

---

### 5. BankingClient.java - GUI Client

**Chức năng**: Giao diện người dùng và kết nối đến server qua RMI.

**Cấu trúc class**:
```java
public class BankingClient extends JFrame {
    private BankingService bankingService;  // Proxy của server
    private ClientCallbackImpl callback;     // Implementation callback
    private String currentAccount;           // Tài khoản hiện tại
    
    // Các component GUI
    private JTextField txtSoBien;
    private JTextField txtTaiKhoanGui;
    private JTextField txtTaiKhoanNhan;
    private JTextField txtNoiDung;
    private JTextArea txtHistory;
    private JButton btnVanTin, btnNapTien, btnRutTien, btnChuyenKhoan;
}
```

**Constructor**:
```java
public BankingClient() {
    setTitle("eBanking Client");
    setSize(500, 450);
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setLocationRelativeTo(null);  // Hiển thị giữa màn hình
    
    initComponents();      // Tạo GUI
    connectToServer();     // Kết nối đến server
    
    // Xử lý khi đóng cửa sổ
    addWindowListener(new WindowAdapter() {
        public void windowClosing(WindowEvent e) {
            disconnect();  // Logout trước khi thoát
        }
    });
}
```

**Phương thức GUI**:

#### `void initComponents()`
- **Chức năng**: Tạo và bố trí các component GUI
- **Cấu trúc layout mới (đã cải tiến)**:
  - **BorderLayout** cho main panel
  - **Top Panel** (BorderLayout):
    - **Input Panel** ở CENTER: GridLayout(4,2) cho 4 hàng input fields
    - **Button Panel** ở EAST: GridLayout(4,1) cho 4 nút xếp dọc bên phải
  - **History Panel** ở CENTER của main panel: Chiếm phần lớn không gian (300px chiều cao)

**Top Panel với Input và Button bên cạnh nhau**:
```java
JPanel topPanel = new JPanel();
topPanel.setLayout(new BorderLayout(10, 0));

// Input Panel bên trái
JPanel inputPanel = new JPanel();
inputPanel.setLayout(new GridLayout(4, 2, 5, 5));  // 4 hàng, 2 cột

inputPanel.add(new JLabel("Số biên:"));
txtSoBien = new JTextField();
inputPanel.add(txtSoBien);
// ... tương tự cho các field khác

// Button Panel bên phải (xếp dọc)
JPanel buttonPanel = new JPanel();
buttonPanel.setLayout(new GridLayout(4, 1, 5, 5));  // 4 hàng, 1 cột

btnVanTin = new JButton("Vấn tin");
btnNapTien = new JButton("Nạp tiền");
btnRutTien = new JButton("Rút tiền");
btnChuyenKhoan = new JButton("Chuyển khoản");

buttonPanel.add(btnVanTin);
buttonPanel.add(btnNapTien);
buttonPanel.add(btnRutTien);
buttonPanel.add(btnChuyenKhoan);

// Kết hợp input và button
topPanel.add(inputPanel, BorderLayout.CENTER);
topPanel.add(buttonPanel, BorderLayout.EAST);
```

**History Panel (đã mở rộng)**:
```java
JPanel historyPanel = new JPanel();
historyPanel.setLayout(new BorderLayout());
historyPanel.setBorder(BorderFactory.createTitledBorder("Lịch sử giao dịch"));

txtHistory = new JTextArea();
txtHistory.setEditable(false);
txtHistory.setFont(new Font("Monospaced", Font.PLAIN, 12));
JScrollPane scrollPane = new JScrollPane(txtHistory);
scrollPane.setPreferredSize(new Dimension(580, 300));  // Tăng chiều cao lên 300px
historyPanel.add(scrollPane, BorderLayout.CENTER);

// Thêm vào main panel
mainPanel.add(topPanel, BorderLayout.NORTH);      // Input + buttons ở trên
mainPanel.add(historyPanel, BorderLayout.CENTER);  // History chiếm phần lớn
```

**Thay đổi kích thước cửa sổ**:
```java
setSize(600, 550);  // Tăng từ 500x450 lên 600x550
```

#### `void connectToServer()`
- **Chức năng**: Kết nối đến RMI server và đăng nhập (tự động tạo tài khoản mới nếu chưa có)
- **Quy trình**:

```java
// 1. Lấy RMI registry
Registry registry = LocateRegistry.getRegistry("localhost", 1099);

// 2. Lookup service theo tên
bankingService = (BankingService) registry.lookup("BankingService");

// 3. Nhập số tài khoản (có hướng dẫn về tự động tạo tài khoản)
String account = JOptionPane.showInputDialog(this, 
    "Nhập số tài khoản (sẽ tự động tạo nếu chưa tồn tại):", 
    "Đăng nhập", 
    JOptionPane.QUESTION_MESSAGE);

// 4. Tạo callback implementation
callback = new ClientCallbackImpl(this);

// 5. Gọi login() trên server (luôn thành công)
bankingService.login(account, callback);
currentAccount = account;

// 6. Kiểm tra số dư để thông báo
double balance = bankingService.checkBalance(account);
String message = balance == 0 ? 
    "Đăng nhập thành công! Tài khoản mới được tạo với số dư: 0" : 
    "Đăng nhập thành công! Số dư hiện tại: " + balance;
JOptionPane.showMessageDialog(this, message);

// 7. Load thông tin tài khoản
handleVanTin();
```

**Xử lý các chức năng**:

#### `void handleVanTin()`
- Gọi `bankingService.getAccountHistory()`
- Hiển thị kết quả trong `txtHistory`
```java
String history = bankingService.getAccountHistory(account);
txtHistory.setText(history);
```

#### `void handleNapTien()`
- Kiểm tra input hợp lệ
- Parse số tiền từ String sang double
- Gọi `bankingService.deposit()`
- Refresh history nếu thành công
```java
double amount = Double.parseDouble(soBienStr);
if (bankingService.deposit(account, amount)) {
    JOptionPane.showMessageDialog(this, "Nạp tiền thành công!");
    handleVanTin();  // Refresh
    txtSoBien.setText("");  // Clear input
}
```

#### `void handleRutTien()`
- Tương tự nạp tiền nhưng gọi `withdraw()`
- Kiểm tra số dư đủ (server sẽ return false nếu không đủ)

#### `void handleChuyenKhoan()`
- Cần đầy đủ: tài khoản gửi, tài khoản nhận, số tiền
- Nội dung chuyển khoản là optional
```java
if (bankingService.transfer(fromAccount, toAccount, amount, content)) {
    JOptionPane.showMessageDialog(this, "Chuyển khoản thành công!");
    handleVanTin();
    // Clear các field
    txtSoBien.setText("");
    txtTaiKhoanNhan.setText("");
    txtNoiDung.setText("");
}
```

#### `void showNotification(String fromAccount, double amount, String content)`
- **Được gọi từ callback** khi nhận chuyển khoản
- **SwingUtilities.invokeLater()**: Đảm bảo chạy trên EDT (Event Dispatch Thread)
```java
SwingUtilities.invokeLater(() -> {
    JOptionPane.showMessageDialog(this, 
        "Bạn nhận được " + amount + " từ TK: " + fromAccount + 
        "\nNội dung: " + content,
        "Thông báo chuyển khoản", 
        JOptionPane.INFORMATION_MESSAGE);
    handleVanTin();  // Refresh để thấy số dư mới
});
```

#### `void disconnect()`
- Gọi khi đóng ứng dụng
- Logout khỏi server
- Unexport callback object
```java
bankingService.logout(currentAccount);
UnicastRemoteObject.unexportObject(callback, true);
```

---

### 6. ClientCallbackImpl - Callback Implementation

**Chức năng**: Inner class implement interface ClientCallback.

```java
class ClientCallbackImpl extends UnicastRemoteObject implements ClientCallback {
    private BankingClient client;
    
    protected ClientCallbackImpl(BankingClient client) throws RemoteException {
        super();  // Export object để server có thể gọi
        this.client = client;
    }
    
    @Override
    public void notifyTransferReceived(String fromAccount, double amount, String content) 
            throws RemoteException {
        // Gọi method của client để hiển thị notification khi NHẬN tiền
        client.showReceivedNotification(fromAccount, amount, content);
    }
    
    @Override
    public void notifyTransferSuccess(String toAccount, double amount, String content) 
            throws RemoteException {
        // Gọi method của client để hiển thị notification khi GỬI tiền thành công
        client.showSentNotification(toAccount, amount, content);
    }
}
```

**Giải thích**:
- Extends `UnicastRemoteObject` để trở thành remote object
- Server có thể gọi `notifyTransfer()` từ xa
- Method này sẽ gọi lại `showNotification()` của BankingClient

---

### 7. accounts.json - File dữ liệu

**Chức năng**: Lưu trữ thông tin tài khoản dưới dạng JSON.

**Cấu trúc**:
```json
[
  {
    "accountNumber": "12345",
    "balance": 5000.0,
    "history": []
  },
  {
    "accountNumber": "67890",
    "balance": 10000.0,
    "history": []
  },
  {
    "accountNumber": "11111",
    "balance": 7500.0,
    "history": []
  }
]
```

**Tài khoản mặc định**:
- **12345**: Số dư 5,000
- **67890**: Số dư 10,000
- **11111**: Số dư 7,500

**Cập nhật tự động**:
- File này được cập nhật sau mỗi giao dịch (deposit, withdraw, transfer)
- History sẽ được thêm vào mảng `history`

**Ví dụ sau khi có giao dịch**:
```json
{
  "accountNumber": "12345",
  "balance": 17000.0,
  "history": [
    "Đã nạp: 10000    Số dư hiện tại: 15000",
    "Đã rút: 3000    Số dư hiện tại: 12000",
    "Đã nhận: 5000    Người chuyển: 67890    Nội dung: Trả tiền"
  ]
}
```

---

## Quy trình hoạt động chi tiết

### 1. Khởi động hệ thống

```
[Server]
  1. Load BankingServer class
  2. Constructor được gọi:
     - Khởi tạo HashMap cho accounts và loggedInClients
     - Load dữ liệu từ accounts.json
  3. Tạo RMI Registry trên port 1099
  4. Bind server object với tên "BankingService"
  5. Đợi client kết nối...

[Client]
  1. Load BankingClient class
  2. Hiển thị GUI
  3. Lookup RMI registry tại localhost:1099
  4. Lấy proxy của BankingService
  5. Hiển thị dialog nhập số tài khoản
  6. Tạo ClientCallbackImpl object
  7. Gọi login() với số tài khoản và callback
  8. Nếu thành công, load thông tin tài khoản
```

### 2. Đăng nhập (Login)

```
[Client]                      [Server]
   |                             |
   |-- login(accountNumber, ---> |
   |    callback)                |
   |                             | Kiểm tra account tồn tại
   |                             | Lưu callback vào Map
   |                             | loggedInClients.put(account, callback)
   | <----------------------- true
   |
   | Lưu currentAccount
   | Gọi handleVanTin()
```

### 3. Vấn tin tài khoản

```
[Client]                      [Server]
   |                             |
   |-- getAccountHistory() ----> |
   |                             | Tìm Account trong Map
   |                             | Tạo string từ balance + history
   | <----- "Số dư: 5000\n..." --|
   |
   | Hiển thị trong txtHistory
```

### 4. Nạp tiền

```
[Client]                      [Server]
   |                             |
   | User nhập số tiền           |
   | Click "Nạp tiền"            |
   |                             |
   |-- deposit(account, 10000)-> |
   |                             | Kiểm tra account và amount > 0
   |                             | balance += amount
   |                             | Thêm vào history
   |                             | saveAccounts() -> Ghi file JSON
   | <----------------------- true
   |
   | Show success message
   | Refresh history
```

### 5. Rút tiền

```
[Client]                      [Server]
   |                             |
   |-- withdraw(account, 3000)-> |
   |                             | Kiểm tra balance >= amount
   |                             | balance -= amount
   |                             | Thêm vào history
   |                             | saveAccounts()
   | <----------------------- true
   |
   | Show success message
   | Refresh history
```

### 6. Chuyển khoản (với bidirectional callback)

```
[Client A - 12345]            [Server]                [Client B - 67890]
   |                             |                             |
   |-- transfer(12345,        -> |                             |
   |    67890, 5000,             |                             |
   |    "Trả tiền")              | 1. Kiểm tra cả 2 account    |
   |                             | 2. Kiểm tra balance đủ      |
   |                             | 3. from.balance -= 5000     |
   |                             | 4. to.balance += 5000       |
   |                             | 5. Cập nhật history (có nội dung) |
   |                             |    From: "Đã chuyển: 5000   |
   |                             |          đến TK: 67890      |
   |                             |          Nội dung: Trả tiền"|
   |                             |    To: "Đã nhận: 5000       |
   |                             |        Người chuyển: 12345  |
   |                             |        Nội dung: Trả tiền"  |
   |                             | 6. saveAccounts()           |
   |                             |                             |
   |                             | 7. Callback cho người nhận  |
   |                             | toCallback.notifyTransfer   |
   |                             |    Received(12345,5000,...)->| 
   |                             |                             | ✅ Nhận notification
   |                             |                             | Show popup:
   |                             |                             | "💰 Nhận 5000 từ 12345
   |                             |                             |  Nội dung: Trả tiền"
   |                             |                             | Auto refresh history
   |                             |                             |
   |                             | 8. Callback cho người gửi   |
   | <-- fromCallback.notify  <--|                             |
   |     TransferSuccess(...)    |                             |
   |                             |                             |
   | ✅ Nhận notification        | <----------------------- true
   | Show popup:                 |                             |
   | "✅ Chuyển khoản thành công!|                             |
   |  Số tiền: 5000              |                             |
   |  Đến TK: 67890              |                             |
   |  Nội dung: Trả tiền"        |                             |
   | Auto refresh history        |                             |
   | Clear input fields          |                             |
```

**Đặc điểm quan trọng**:
- ✅ **Client A** nhận callback xác nhận chuyển khoản thành công
- ✅ **Client B** nhận callback thông báo có tiền chuyển đến
- ✅ **Cả 2 client** đều tự động refresh số dư và lịch sử
- ✅ **Nội dung chuyển tiền** được lưu trong lịch sử của cả 2 bên
- ✅ Nếu callback thất bại (client offline), giao dịch vẫn hoàn tất

### 7. Đăng xuất

```
[Client]                      [Server]
   |                             |
   | User đóng cửa sổ            |
   | windowClosing() triggered   |
   |                             |
   |-- logout(accountNumber) --> |
   |                             | loggedInClients.remove(account)
   |                             |
   | unexportObject(callback)    |
   | Exit                        |
```

---

## Giải thích các khái niệm RMI quan trọng

### 1. Remote Interface
```java
public interface BankingService extends Remote {
    double checkBalance(String accountNumber) throws RemoteException;
}
```
- Extends `Remote`: Đánh dấu interface có thể được gọi từ xa
- Throws `RemoteException`: Bắt buộc để xử lý lỗi network

### 2. UnicastRemoteObject
```java
public class BankingServer extends UnicastRemoteObject 
        implements BankingService {
    protected BankingServer() throws RemoteException {
        super();  // Export object
    }
}
```
- Export object để có thể nhận remote call
- Tạo socket listener tự động
- Alternative: Sử dụng `UnicastRemoteObject.exportObject()`

### 3. RMI Registry
```java
// Server
Registry registry = LocateRegistry.createRegistry(1099);
registry.rebind("BankingService", server);

// Client
Registry registry = LocateRegistry.getRegistry("localhost", 1099);
BankingService service = (BankingService) registry.lookup("BankingService");
```
- **Registry**: Giống như "phone book" cho remote objects
- **Port 1099**: Default port của RMI
- **rebind()**: Đăng ký service với một tên
- **lookup()**: Tìm service theo tên, trả về proxy object

### 4. Stub và Skeleton (Behind the scenes)
```
[Client]                [Stub]     Network     [Skeleton]              [Server]
   |                       |                        |                      |
   | method()           -> | Serialize           -> | Deserialize       -> | method()
   | call                  | parameters             | parameters           | execution
   |                       | Send                   | Receive              |
   | <----------------------| Receive             <- | Send              <- | return
   | result                | Deserialize            | Serialize            | result
```
- **Stub (Client-side)**: Proxy object, chuyển đổi method call thành network request
- **Skeleton (Server-side)**: Nhận request, gọi method thực, trả về kết quả

### 5. Callback Mechanism
```java
// Server có reference đến client's remote object
ClientCallback clientCallback = loggedInClients.get(accountNumber);
clientCallback.notifyTransfer(...);  // Gọi ngược lại client
```
- Client cũng là một remote object (extends UnicastRemoteObject)
- Server có thể gọi method của client
- **Bidirectional communication**

---

## Xử lý đồng bộ (Synchronization)

### Tại sao cần synchronized?
```java
public synchronized boolean deposit(String accountNumber, double amount) {
    // Multiple clients có thể gọi cùng lúc
}
```

**Kịch bản không có synchronized**:
```
Time    Client A                Client B
  1     Read balance = 5000     -
  2     -                       Read balance = 5000
  3     Calculate: 5000+1000    -
  4     -                       Calculate: 5000+2000
  5     Write balance = 6000    -
  6     -                       Write balance = 7000 (WRONG!)
```
Balance cuối cùng là 7000 thay vì 8000 (lost update problem)

**Với synchronized**:
```
Time    Client A                Client B
  1     Lock acquired           -
  2     Read balance = 5000     Waiting...
  3     Calculate: 5000+1000    Waiting...
  4     Write balance = 6000    Waiting...
  5     Lock released           Lock acquired
  6     -                       Read balance = 6000
  7     -                       Calculate: 6000+2000
  8     -                       Write balance = 8000
```

---

## Xử lý lỗi và Exception

### 1. RemoteException
```java
try {
    bankingService.deposit(account, amount);
} catch (RemoteException e) {
    // Network error, server down, timeout...
    JOptionPane.showMessageDialog(this, 
        "Lỗi kết nối: " + e.getMessage());
}
```

### 2. NumberFormatException
```java
try {
    double amount = Double.parseDouble(txtSoBien.getText());
} catch (NumberFormatException e) {
    JOptionPane.showMessageDialog(this, "Số tiền không hợp lệ!");
}
```

### 3. Callback failure
```java
try {
    toCallback.notifyTransfer(fromAccount, amount, content);
} catch (RemoteException e) {
    // Client có thể đã disconnect
    System.err.println("Failed to notify client");
    // Transaction vẫn thành công, chỉ notification thất bại
}
```

---

## Cách biên dịch và chạy

### Yêu cầu
- **JDK 8+**
- **Gson library**: Download từ [Maven Repository](https://mvnrepository.com/artifact/com.google.code.gson/gson)

### Bước 1: Download Gson
```bash
# Download gson-2.10.1.jar hoặc version mới hơn
# Đặt file .jar vào cùng thư mục với source code
```

### Bước 2: Biên dịch
```bash
# Windows
javac -cp ".;gson-2.10.1.jar" *.java

# Linux/Mac
javac -cp ".:gson-2.10.1.jar" *.java
```

### Bước 3: Chạy Server
```bash
# Windows
java -cp ".;gson-2.10.1.jar" BankingServer

# Linux/Mac
java -cp ".:gson-2.10.1.jar" BankingServer
```

Output:
```
Created default accounts.
Banking Server is running on port 1099...
```

### Bước 4: Chạy Client
```bash
# Mở terminal mới
# Windows
java -cp ".;gson-2.10.1.jar" BankingClient

# Linux/Mac
java -cp ".:gson-2.10.1.jar" BankingClient
```

### Chạy nhiều Client
- Mở thêm terminal và chạy lại lệnh trên
- Mỗi client có thể login với tài khoản khác nhau
- Test callback bằng cách chuyển tiền giữa các client

---

## Các tính năng nổi bật

### 1. Bidirectional Real-time Notification (Callback)
- **Người nhận (Client B)**: Nhận notification ngay lập tức khi có tiền chuyển đến
  - Popup: "💰 Bạn nhận được X từ TK: Y \n Nội dung: Z"
  - Tự động refresh số dư và lịch sử
- **Người gửi (Client A)**: Nhận xác nhận callback khi chuyển thành công
  - Popup: "✅ Chuyển khoản thành công! \n Số tiền: X \n Đến TK: Y \n Nội dung: Z"
  - Tự động refresh số dư và lịch sử
- Không cần F5 hay polling
- Giao dịch vẫn hoàn tất ngay cả khi callback thất bại (client offline)

### 2. Persistent Storage (JSON)
- Dữ liệu không bị mất khi tắt server
- Dễ dàng xem và chỉnh sửa bằng text editor
- Lịch sử giao dịch được lưu đầy đủ với nội dung chuyển tiền

### 3. Transaction History
- Mỗi giao dịch đều được ghi lại
- Hiển thị đầy đủ thông tin: loại giao dịch, số tiền, số dư sau giao dịch

### 4. Thread-safe
- Sử dụng synchronized để tránh race condition
- An toàn khi nhiều client giao dịch đồng thời

### 5. User-friendly GUI
- Giao diện Swing rõ ràng, dễ sử dụng
- Validation input
- Thông báo lỗi và thành công

---

## Hạn chế và cải tiến có thể làm

### Hạn chế hiện tại

1. **Không có authentication**: Chỉ cần số tài khoản, không cần password
2. **Không có mã hóa**: Dữ liệu truyền qua mạng plain text
3. **Single point of failure**: Chỉ có 1 server, nếu crash thì toàn hệ thống down
4. **Không có transaction rollback**: Nếu lỗi giữa chừng không thể hoàn tác
5. **File I/O performance**: Ghi file sau mỗi transaction có thể chậm

### Cải tiến đề xuất

1. **Thêm password**:
```java
boolean login(String accountNumber, String password, ClientCallback callback);
```

2. **Sử dụng database**:
- Thay JSON bằng MySQL/PostgreSQL
- Transaction support
- Better performance

3. **Thêm SSL/TLS**:
```java
System.setProperty("javax.net.ssl.keyStore", "keystore.jks");
```

4. **Load balancing**:
- Multiple server instances
- Distribute load

5. **Logging**:
```java
import java.util.logging.Logger;
private static final Logger LOGGER = Logger.getLogger(BankingServer.class.getName());
LOGGER.info("Transaction completed: " + accountNumber);
```

6. **Input validation**:
- Kiểm tra số tài khoản format
- Giới hạn số tiền min/max
- Rate limiting

---

## Troubleshooting

### Client không nhận notification khi có chuyển khoản
**Nguyên nhân**: Client offline hoặc network bị ngắt
**Giải pháp**:
- Đây là hành vi bình thường! Giao dịch vẫn thành công
- Click nút "Vấn tin" để refresh và thấy số dư mới
- Xem giải thích chi tiết tại [CALLBACK_EXPLANATION.md](./CALLBACK_EXPLANATION.md)

**Lưu ý quan trọng**: 
> **"Giao dịch vẫn thành công ngay cả khi callback thất bại"**
> 
> Callback chỉ là thông báo real-time (notification), không phải phần bắt buộc của giao dịch. Nếu client offline hoặc network bị lỗi, callback sẽ thất bại nhưng:
> - ✅ Tiền vẫn được chuyển thành công
> - ✅ File JSON đã được lưu
> - ✅ Lịch sử giao dịch đã được ghi nhận
> - ⚠️ Client chỉ cần click "Vấn tin" để thấy số dư mới

### Lỗi: java.rmi.ConnectException: Connection refused
**Nguyên nhân**: Server chưa chạy hoặc port 1099 bị block
**Giải pháp**:
- Chạy server trước
- Kiểm tra firewall
- Đổi port nếu cần

### Lỗi: java.rmi.NotBoundException: BankingService
**Nguyên nhân**: Service chưa được bind
**Giải pháp**:
- Đảm bảo server đã chạy và không có lỗi
- Kiểm tra tên service khớp nhau

### Lỗi: ClassNotFoundException
**Nguyên nhân**: Gson library không có trong classpath
**Giải pháp**:
```bash
java -cp ".;gson-2.10.1.jar" BankingServer
```

### Lỗi: java.io.StreamCorruptedException
**Nguyên nhân**: File JSON bị corrupt
**Giải pháp**:
- Xóa accounts.json và để server tạo lại
- Hoặc sửa file JSON bằng tay

### Client không nhận notification
**Nguyên nhân**: Callback chưa được export hoặc firewall block
**Giải pháp**:
- Đảm bảo ClientCallbackImpl extends UnicastRemoteObject
- Kiểm tra firewall cho phép inbound connection

---

## Tổng kết

Hệ thống eBanking này minh họa đầy đủ các khái niệm RMI:
- **Remote interface và implementation**
- **RMI registry để lookup service**
- **Callback mechanism cho bidirectional communication**
- **Serialization để truyền object**
- **Synchronization cho multi-threading**
- **GUI với Swing**
- **Persistent storage với JSON**

Đây là một ví dụ tốt để học và hiểu về distributed systems với Java RMI.
