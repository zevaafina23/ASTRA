package ta;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;

public class TUGASAKHIR extends JFrame {

    // =====================================================
    // DATA
    // =====================================================
    private ArrayList<Mahasiswa> daftarUser = new ArrayList<>();
    private ArrayList<Tugas> daftarTugas = new ArrayList<>();
    private ArrayList<Reminder> daftarReminder = new ArrayList<>();
    private ArrayList<JadwalKuliah> daftarJadwal = new ArrayList<>();
    private Connection conn;

    private Mahasiswa userLogin;

    private CardLayout appLayout;
    private JPanel appPanel;

    private JLabel lblWelcome;
    private JLabel lblHomeHello;
    private JPanel homeTaskPanel;

    private JPanel tugasListPanel;
    private JPanel reminderListPanel;
    private JPanel jadwalListPanel;
    
    private JTextField txtCariTugasHome;
    private JLabel lblTotalTugas;
    private JLabel lblTugasSelesai;
    private JLabel lblTugasBelumSelesai;

    // FORM TUGAS
    private JTextField txtNamaTugas;
    private JComboBox<String> cbPrioritas;
    private JSpinner spDeadline;
    private JComboBox<String> cbModul;

    // FORM REMINDER
    private JTextField txtJudulReminder;
    private JComboBox<String> cbTugasReminder;
    private JSpinner spReminderDate;
    private JSpinner spReminderClock;

    // FORM JADWAL
    private JTextField txtMataKuliah, txtHari, txtJam, txtRuangan, txtDosen;

    // =====================================================
    // PALETTE WARNA
    // =====================================================
    private final Color BG = new Color(245, 235, 220);
    private final Color CARD = new Color(255, 250, 252);
    private final Color CORAL = new Color(248, 123, 116);
    private final Color PEACH = new Color(255, 196, 181);
    private final Color PINK = new Color(244, 144, 178);
    private final Color LAVENDER = new Color(227, 212, 255);
    private final Color MINT = new Color(125, 197, 170);
    private final Color MILK = new Color(255, 229, 236);
    private final Color TEXT_DARK = new Color(75, 55, 60);
    private final Color TEXT_SOFT = new Color(145, 105, 110);
    private final Color WHITE = Color.WHITE;
    private final Color SOFT_YELLOW = new Color(255, 220, 120);
    private final Color BROWN = new Color(120, 85, 60);
    private final Color GREEN = new Color(100, 180, 120);
    private final Color GREEN_DARK = new Color(60, 140, 90);

    // =====================================================
    // DATABASE
    // =====================================================
    private void connectDB() {
        try {
            String url = "jdbc:mysql://localhost:3306/astra_db";
            String user = "root";
            String pass = "";

            conn = DriverManager.getConnection(url, user, pass);
            System.out.println("Koneksi berhasil!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Koneksi database gagal: " + e.getMessage());
        }
    }
    
    private void loadMatkulDariJadwal() {
        try {
            if (cbModul != null) {
                cbModul.removeAllItems();
                if (userLogin == null) return;
                
                String sql = "SELECT DISTINCT mata_kuliah FROM jadwal WHERE nim = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, userLogin.getNim());
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    cbModul.addItem(rs.getString("mata_kuliah"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void sortTugasByPrioritas() {
        daftarTugas.sort((a, b) -> {
            return getPrioritasValue(b.getPrioritas()) - getPrioritasValue(a.getPrioritas());
        });
    }
    private Date parseTanggal(String tanggal) {
    try {
        return new SimpleDateFormat("dd MMMM yyyy").parse(tanggal);
    } catch (Exception e) {
        return new Date();
    }
}

     private void sortTugasByDeadline() {
    daftarTugas.sort((t1, t2) -> {
        Date d1 = parseTanggal(t1.getDeadline());
        Date d2 = parseTanggal(t2.getDeadline());
        return d1.compareTo(d2); 
    });
}
     
    private int getPrioritasValue(String p) {
        switch (p) {
            case "Tinggi": return 3;
            case "Sedang": return 2;
            case "Rendah": return 1;
            default: return 0;
        }
    }
    
    // =====================================================
    // CONSTRUCTOR
    // =====================================================
    public TUGASAKHIR() {
        setTitle("ASTRA - Academic Schedule and Task Reminder Assistant");
        setSize(430, 850);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);
        
        connectDB();
        loadUsersFromDB();

        appLayout = new CardLayout();
        appPanel = new JPanel(appLayout);

        appPanel.add(panelAwal(), "AWAL");
        appPanel.add(panelLogin(), "LOGIN");
        appPanel.add(panelSignup(), "SIGNUP");
        appPanel.add(panelMobileApp(), "APP");

        add(appPanel);

        // [TAMBAHAN] Mulai jalankan pengecek notifikasi
        startReminderChecker();

        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(
                    this,
                    "Selamat datang di ASTRA ✨\nAcademic Schedule and Task Reminder Assistant",
                    "ASTRA",
                    JOptionPane.INFORMATION_MESSAGE
            );
            appLayout.show(appPanel, "AWAL");
        });
    }

    // =====================================================
    // ABSTRACT CLASS & INTERFACE
    // =====================================================
    static abstract class ItemAkademik {
        private String nama;
        private boolean selesai;

        public ItemAkademik(String nama) {
            this.nama = nama;
            this.selesai = false;
        }

        public String getNama() { return nama; }
        public void setNama(String nama) { this.nama = nama; }
        public boolean isSelesai() { return selesai; }
        public void setSelesai(boolean selesai) { this.selesai = selesai; }
    }

    interface BisaDitandai {
        void tandaiSelesai();
    }

    // =====================================================
    // CLASSES
    // =====================================================
    static class Mahasiswa {
        private String nim;
        private String nama;
        private String password;

        public Mahasiswa(String nim, String nama, String password) {
            this.nim = nim;
            this.nama = nama;
            this.password = password;
        }

        public String getNim() { return nim; }
        public String getNama() { return nama; }
        public String getPassword() { return password; }
    }

    static class Tugas extends ItemAkademik implements BisaDitandai {
        private String mataKuliah;
        private String deadline;
        private String prioritas;

        public Tugas(String nama, String mataKuliah, String deadline, String prioritas) {
            super(nama);
            this.mataKuliah = mataKuliah;
            this.deadline = deadline;
            this.prioritas = prioritas;
        }

        public String getMataKuliah() { return mataKuliah; }
        public void setMataKuliah(String mataKuliah) { this.mataKuliah = mataKuliah; }
        public String getDeadline() { return deadline; }
        public void setDeadline(String deadline) { this.deadline = deadline; }
        public String getPrioritas() { return prioritas; }
        public void setPrioritas(String prioritas) { this.prioritas = prioritas; }

        @Override
        public void tandaiSelesai() { setSelesai(true); }
    }

    static class Reminder extends ItemAkademik {
        private String tugasTerkait;
        private String waktu;
        private boolean notified; // [TAMBAHAN] penanda apakah sudah dinotifikasi

        public Reminder(String nama, String tugasTerkait, String waktu) {
            super(nama);
            this.tugasTerkait = tugasTerkait;
            this.waktu = waktu;
            this.notified = false; // [TAMBAHAN] inisialisasi awal false
        }

        public String getTugasTerkait() { return tugasTerkait; }
        public String getWaktu() { return waktu; }
        public boolean isNotified() { return notified; }
        public void setNotified(boolean notified) { this.notified = notified; }
    }

    static class JadwalKuliah {
    private String mataKuliah;
    private String hari;
    private String jam;
    private String ruangan;
    private String dosen;

    public JadwalKuliah(String mataKuliah, String hari, String jam, String ruangan, String dosen) {
        setMataKuliah(mataKuliah);
        setHari(hari);
        setJam(jam);
        setRuangan(ruangan);
        setDosen(dosen);
    }

    // hanya huruf dan spasi
    private boolean isValidText(String text) {
        return text.matches("[a-zA-Z\\s]+");
    }

    // format jam: 08:00 - 10:00
    private boolean isValidJam(String jam) {
        return jam.matches("\\d{2}:\\d{2}\\s-\\s\\d{2}:\\d{2}");
    }

    public String getMataKuliah() { return mataKuliah; }
    public void setMataKuliah(String mataKuliah) {
        if (!isValidText(mataKuliah)) {
            throw new IllegalArgumentException("Mata kuliah tidak boleh mengandung angka!");
        }
        this.mataKuliah = mataKuliah;
    }

    public String getHari() { return hari; }
    public void setHari(String hari) {
        if (!isValidText(hari)) {
            throw new IllegalArgumentException("Hari tidak boleh mengandung angka!");
        }
        this.hari = hari;
    }

    public String getJam() { return jam; }
    public void setJam(String jam) {
        if (!isValidJam(jam)) {
            throw new IllegalArgumentException("Format jam harus seperti 08:00 - 10:00 dan tidak boleh huruf!");
        }
        this.jam = jam;
    }

    public String getRuangan() { return ruangan; }
    public void setRuangan(String ruangan) {
        this.ruangan = ruangan;
    }

    public String getDosen() { return dosen; }
    public void setDosen(String dosen) {
        if (!isValidText(dosen)) {
            throw new IllegalArgumentException("Nama dosen tidak boleh mengandung angka!");
        }
        this.dosen = dosen;
    }
}

    // =====================================================
    // VALIDASI
    // =====================================================
    private boolean isNamaValid(String nama) { return nama.matches("[a-zA-Z0-9\\s.,'-]+"); }
    private boolean isNimValid(String nim) { return nim.matches("\\d{12}"); }
    private boolean isPasswordValid(String password) { return password.length() >= 8; }

    // =====================================================
    // HALAMAN AWAL
    // =====================================================
    private JPanel panelAwal() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(90, 35, 90, 35));

        JPanel logoCard = roundedPanel(CORAL, 35);
        logoCard.setLayout(new BorderLayout());
        logoCard.setPreferredSize(new Dimension(300, 170));
        logoCard.setMaximumSize(new Dimension(320, 170));
        logoCard.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoCard.setBorder(new EmptyBorder(40, 20, 40, 20));

        JLabel logo = new JLabel("ASTRA", SwingConstants.CENTER);
        logo.setFont(new Font("SansSerif", Font.BOLD, 34));
        logo.setForeground(WHITE);

        JPanel logoInner = new JPanel();
        logoInner.setOpaque(false);
        logoInner.setLayout(new BoxLayout(logoInner, BoxLayout.Y_AXIS));
        logoInner.add(Box.createVerticalGlue());
        logoInner.add(logo);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logoInner.add(Box.createRigidArea(new Dimension(0, 8)));
        logoCard.add(logoInner, BorderLayout.CENTER);

        JLabel subtitle = new JLabel("Academic Schedule and Task Reminder Assistant");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(TEXT_DARK);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JButton btnLogin = new JButton("Login");
        styleButton(btnLogin, CORAL, WHITE);
        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnLogin.addActionListener(e -> appLayout.show(appPanel, "LOGIN"));

        JButton btnSignup = new JButton("Sign Up");
        styleButton(btnSignup, SOFT_YELLOW, TEXT_DARK);
        btnSignup.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnSignup.addActionListener(e -> appLayout.show(appPanel, "SIGNUP"));

        center.add(Box.createVerticalGlue());
        center.add(logoCard);
        center.add(Box.createRigidArea(new Dimension(0, 20)));
        center.add(subtitle);
        center.add(Box.createRigidArea(new Dimension(0, 35)));
        center.add(btnLogin);
        center.add(Box.createRigidArea(new Dimension(0, 15)));
        center.add(btnSignup);
        center.add(Box.createVerticalGlue());

        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // LOGIN SCREEN
    // =====================================================
    private JPanel panelLogin() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(80, 35, 80, 35));

        JLabel title = new JLabel("Login");
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(CORAL);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField txtNim = buatPlaceholderField("Masukkan NIM");
        JPasswordField txtPassword = buatPlaceholderPassword("Masukkan Password");
        
        JButton btnLogin = new JButton("Masuk");
        styleButton(btnLogin, CORAL, WHITE);
        btnLogin.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnBack = new JButton("Kembali");
        styleButton(btnBack, PINK, WHITE);
        btnBack.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnBack.addActionListener(e -> appLayout.show(appPanel, "AWAL"));

        btnLogin.addActionListener(e -> {
            try {
                String nim = getRealText(txtNim, "Masukkan NIM");
                String password = new String(txtPassword.getPassword()).trim();

                if (nim.isEmpty() || password.isEmpty() || password.equals("Masukkan Password")) {
                    throw new IllegalArgumentException("NIM dan Password harus diisi!");
                }
                if (!isNimValid(nim)) {
                    throw new IllegalArgumentException("NIM harus berupa 12 digit angka!");
                }
                if (!isPasswordValid(password)) {
                    throw new IllegalArgumentException("Password minimal 8 karakter!");
                }

                Mahasiswa ditemukan = null;
                for (Mahasiswa m : daftarUser) {
                    if (m.getNim().equals(nim) && m.getPassword().equals(password)) {
                        ditemukan = m;
                        break;
                    }
                }

                if (ditemukan == null) {
                    throw new IllegalArgumentException("NIM atau Password salah!");
                }

                userLogin = ditemukan;
                lblWelcome.setText("Hi, " + userLogin.getNama() + " ✨");
                
                loadTugasFromDB(userLogin.getNim());
                loadReminderFromDB(userLogin.getNim());
                loadJadwalFromDB(userLogin.getNim());

                updateGreeting();
                refreshSemuaUI();
                
                appLayout.show(appPanel, "APP");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Login Gagal", JOptionPane.WARNING_MESSAGE);
            }
        });

        center.add(Box.createVerticalGlue());
        center.add(title);
        center.add(Box.createRigidArea(new Dimension(0, 30)));
        center.add(txtNim);
        center.add(Box.createRigidArea(new Dimension(0, 15)));
        center.add(txtPassword);
        center.add(Box.createRigidArea(new Dimension(0, 25)));
        center.add(btnLogin);
        center.add(Box.createRigidArea(new Dimension(0, 12)));
        center.add(btnBack);
        center.add(Box.createVerticalGlue());

        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // SIGN UP SCREEN
    // =====================================================
    private JPanel panelSignup() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setBorder(new EmptyBorder(80, 35, 80, 35));
        
        JLabel title = new JLabel("Sign Up");
        title.setFont(new Font("SansSerif", Font.BOLD, 28));
        title.setForeground(CORAL);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JTextField txtNama = buatPlaceholderField("Masukkan Nama");
        JTextField txtNim = buatPlaceholderField("Masukkan NIM");
        JPasswordField txtPassword = buatPlaceholderPassword("Masukkan Password");

        JButton btnSignup = new JButton("Daftar");
        styleButton(btnSignup, CORAL, WHITE);
        btnSignup.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JButton btnBack = new JButton("Kembali");
        styleButton(btnBack, PINK, WHITE);
        btnBack.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnBack.addActionListener(e -> appLayout.show(appPanel, "AWAL"));
        
        btnSignup.addActionListener(e -> {
            try {
                String nama = getRealText(txtNama, "Masukkan Nama");
                String nim = getRealText(txtNim, "Masukkan NIM");
                String password = new String(txtPassword.getPassword()).trim();

                if (nama.isEmpty() || nim.isEmpty() || password.isEmpty() || password.equals("Masukkan Password")) {
                    throw new IllegalArgumentException("Semua field sign up harus diisi!");
                }
                if (!isNamaValid(nama)) {
                    throw new IllegalArgumentException("Nama tidak valid!");
                }
                if (!isNimValid(nim)) {
                    throw new IllegalArgumentException("NIM harus berupa 12 digit angka!");
                }
                if (!isPasswordValid(password)) {
                    throw new IllegalArgumentException("Password minimal 8 karakter!");
                }
                for (Mahasiswa m : daftarUser) {
                    if (m.getNim().equals(nim)) {
                        throw new IllegalArgumentException("NIM sudah terdaftar!");
                    }
                }

                Mahasiswa userBaru = new Mahasiswa(nim, nama, password);
                daftarUser.add(userBaru);
                saveUserToDB(userBaru);

                JOptionPane.showMessageDialog(this, "Akun berhasil dibuat! Silakan login.");
                appLayout.show(appPanel, "LOGIN");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Sign Up Gagal", JOptionPane.WARNING_MESSAGE);
            }
        });

        center.add(Box.createVerticalGlue());
        center.add(title);
        center.add(Box.createRigidArea(new Dimension(0, 30)));
        center.add(txtNama);
        center.add(Box.createRigidArea(new Dimension(0, 15)));
        center.add(txtNim);
        center.add(Box.createRigidArea(new Dimension(0, 15)));
        center.add(txtPassword);
        center.add(Box.createRigidArea(new Dimension(0, 25)));
        center.add(btnSignup);
        center.add(Box.createRigidArea(new Dimension(0, 12)));
        center.add(btnBack);
        center.add(Box.createVerticalGlue());

        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // APP CONTAINER
    // =====================================================
    private JPanel panelMobileApp() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG);

        JPanel topBar = roundedPanel(CORAL, 0, 0, 28, 28);
        topBar.setLayout(new BorderLayout());
        topBar.setBorder(new EmptyBorder(16, 20, 16, 20));
        
        JLabel title = new JLabel("ASTRA");
        title.setForeground(WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));

        lblWelcome = new JLabel("Hi, User ✨");
        lblWelcome.setForeground(new Color(255, 245, 245));
        lblWelcome.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(title);
        left.add(lblWelcome);

        JButton btnProfile = new JButton("👁");
        btnProfile.setFocusPainted(false);
        btnProfile.setBackground(SOFT_YELLOW);
        btnProfile.setForeground(TEXT_DARK);
        btnProfile.setFont(new Font("SansSerif", Font.BOLD, 16));
        btnProfile.setBorder(new EmptyBorder(12, 14, 12, 14));
        btnProfile.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnProfile.addActionListener(e -> showProfileDialog());

        topBar.add(left, BorderLayout.WEST);
        topBar.add(btnProfile, BorderLayout.EAST);

        CardLayout pageLayout = new CardLayout();
        JPanel contentPanel = new JPanel(pageLayout);

        JPanel pageHome = halamanHome();
        JPanel pageTugas = halamanTugas();
        JPanel pageReminder = halamanReminder();
        JPanel pageJadwal = halamanJadwal();

        contentPanel.add(pageHome, "HOME");
        contentPanel.add(pageTugas, "TUGAS");
        contentPanel.add(pageReminder, "REMINDER");
        contentPanel.add(pageJadwal, "JADWAL");
        
        JPanel bottomNav = new JPanel(new GridLayout(1, 4, 8, 0));
        bottomNav.setBackground(MILK);
        bottomNav.setBorder(new EmptyBorder(10, 10, 10, 10));
        bottomNav.setPreferredSize(new Dimension(430, 85));
        
        JButton btnHome = navButton("🏠", "Home");
        JButton btnTugas = navButton("💼", "Tugas");
        JButton btnReminder = navButton("⏰", "Reminder");
        JButton btnJadwal = navButton("📋", "Jadwal");
        
        btnHome.addActionListener(e -> pageLayout.show(contentPanel, "HOME"));
        btnTugas.addActionListener(e -> pageLayout.show(contentPanel, "TUGAS"));
        btnReminder.addActionListener(e -> pageLayout.show(contentPanel, "REMINDER"));
        btnJadwal.addActionListener(e -> pageLayout.show(contentPanel, "JADWAL"));

        bottomNav.add(btnHome);
        bottomNav.add(btnTugas);
        bottomNav.add(btnReminder);
        bottomNav.add(btnJadwal);
        
        root.add(topBar, BorderLayout.NORTH);
        root.add(contentPanel, BorderLayout.CENTER);
        root.add(bottomNav, BorderLayout.SOUTH);

        return root;
    }

    // =====================================================
    // HALAMAN HOME 
    // =====================================================
    private JPanel halamanHome() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(245, 235, 220)); 

        JPanel content = new JPanel();
        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setBackground(panel.getBackground());
        content.setBackground(panel.getBackground());
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 20, 20, 20));
        content.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        content.setAlignmentX(Component.CENTER_ALIGNMENT);

        // HEADER
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setAlignmentX(Component.CENTER_ALIGNMENT);
        header.setOpaque(false);
        header.setMaximumSize(new Dimension(350, 80));

        lblHomeHello = new JLabel("Hello, User");
        lblHomeHello.setFont(new Font("SansSerif", Font.PLAIN, 24));
        lblHomeHello.setForeground(TEXT_DARK);
        lblHomeHello.setAlignmentX(Component.CENTER_ALIGNMENT);
        lblHomeHello.setHorizontalAlignment(SwingConstants.CENTER);
        
        JLabel subGreeting = new JLabel("Semangat menyelesaikan tugas hari ini ✨");
        subGreeting.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subGreeting.setForeground(TEXT_SOFT);
        subGreeting.setAlignmentX(Component.CENTER_ALIGNMENT);
        subGreeting.setHorizontalAlignment(SwingConstants.CENTER);
        
        JPanel greetBox = new JPanel();
        greetBox.setOpaque(false);
        greetBox.setLayout(new BoxLayout(greetBox, BoxLayout.Y_AXIS));
        greetBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        greetBox.add(lblHomeHello);
        greetBox.add(Box.createRigidArea(new Dimension(0, 5)));
        greetBox.add(subGreeting);

        header.add(greetBox);
        
        // SEARCH CARD
        JPanel searchCard = roundedPanel(new Color(120, 200, 170), 28);
        searchCard.setLayout(new BoxLayout(searchCard, BoxLayout.Y_AXIS));
        searchCard.setBorder(new EmptyBorder(20, 20, 20, 20));
        searchCard.setMaximumSize(new Dimension(350, 130));
        searchCard.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Cari Tugas 🔍");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        txtCariTugasHome = new JTextField();
        txtCariTugasHome.setMaximumSize(new Dimension(300, 38));
        txtCariTugasHome.setPreferredSize(null);
        txtCariTugasHome.setFont(new Font("SansSerif", Font.PLAIN, 14));
        txtCariTugasHome.setBorder(new CompoundBorder(
                new LineBorder(Color.WHITE, 1, true),
                new EmptyBorder(8, 12, 8, 12)
        ));
        txtCariTugasHome.setText("Cari tugas...");
        txtCariTugasHome.setForeground(Color.GRAY);
        
        txtCariTugasHome.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (txtCariTugasHome.getText().equals("Cari tugas...")) {
                    txtCariTugasHome.setText("");
                    txtCariTugasHome.setForeground(Color.BLACK);
                }
            }
            public void focusLost(FocusEvent e) {
                if (txtCariTugasHome.getText().trim().isEmpty()) {
                    txtCariTugasHome.setText("Cari tugas...");
                    txtCariTugasHome.setForeground(Color.GRAY);
                }
            }
        });
        
        txtCariTugasHome.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                refreshHome();
            }
        });
        
        searchCard.add(title);
        searchCard.add(Box.createRigidArea(new Dimension(0, 12)));
        searchCard.add(txtCariTugasHome);

        // STATISTIK
        JLabel statTitle = new JLabel("Ringkasan Tugas");
        statTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        statTitle.setForeground(TEXT_DARK);
        statTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        statTitle.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel statistikPanel = new JPanel(new GridLayout(1, 3, 10, 10));
        statistikPanel.setOpaque(false);
        statistikPanel.setMaximumSize(new Dimension(350, 100));
        statistikPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        lblTotalTugas = new JLabel("0", SwingConstants.CENTER);
        lblTugasSelesai = new JLabel("0", SwingConstants.CENTER);
        lblTugasBelumSelesai = new JLabel("0", SwingConstants.CENTER);

        statistikPanel.add(cardStatistik("Total Tugas", lblTotalTugas, PEACH));
        statistikPanel.add(cardStatistik("Selesai", lblTugasSelesai, MINT));
        statistikPanel.add(cardStatistik("Belum", lblTugasBelumSelesai, LAVENDER));

        // LIST TUGAS
        JLabel tugasTitle = new JLabel("Tugas Belum Dikerjakan");
        tugasTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        tugasTitle.setForeground(TEXT_DARK);
        tugasTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        tugasTitle.setHorizontalAlignment(SwingConstants.CENTER);

        homeTaskPanel = new JPanel();
        homeTaskPanel.setLayout(new BoxLayout(homeTaskPanel, BoxLayout.Y_AXIS));
        homeTaskPanel.setOpaque(false);
        homeTaskPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(header);
        content.add(Box.createRigidArea(new Dimension(0, 25)));
        content.add(searchCard);
        content.add(Box.createRigidArea(new Dimension(0, 25)));
        content.add(statTitle);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(statistikPanel);
        content.add(Box.createRigidArea(new Dimension(0, 25)));
        content.add(tugasTitle);
        content.add(Box.createRigidArea(new Dimension(0, 12)));
        content.add(homeTaskPanel);
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;

        centerWrapper.add(content, gbc);

        JScrollPane scroll = new JScrollPane(centerWrapper);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(panel.getBackground());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // HALAMAN TUGAS
    // =====================================================
    private JPanel halamanTugas() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel content = new JPanel();
        content.setBackground(BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel form = buatCard();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Tambah Tugas");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(GREEN_DARK);
        txtNamaTugas = buatPlaceholderField("Masukkan Nama Tugas");

        JLabel lblMatkul = new JLabel("Pilih Matkul");
        lblMatkul.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblMatkul.setForeground(BROWN);

        cbModul = new JComboBox<>();
        styleCombo(cbModul);

        JLabel lblDeadline = new JLabel("Deadline");
        lblDeadline.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblDeadline.setForeground(BROWN);

        spDeadline = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor deadlineEditor = new JSpinner.DateEditor(spDeadline, "dd MMMM yyyy");
        spDeadline.setEditor(deadlineEditor);
        styleSpinner(spDeadline);

        JLabel lblPrioritas = new JLabel("Prioritas");
        lblPrioritas.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblPrioritas.setForeground(BROWN);
        
        cbPrioritas = new JComboBox<>(new String[]{"Tinggi", "Sedang", "Rendah"});
        styleCombo(cbPrioritas);

        JButton btnTambah = new JButton("Tambah Tugas");
        styleButton(btnTambah, GREEN, Color.WHITE);
        btnTambah.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnTambah.addActionListener(e -> tambahTugas());

        form.add(title);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(txtNamaTugas);
        form.add(Box.createRigidArea(new Dimension(0, 12)));
        form.add(lblMatkul); 
        form.add(Box.createRigidArea(new Dimension(0, 5)));
        form.add(cbModul); 
        form.add(Box.createRigidArea(new Dimension(0, 12)));
        form.add(lblDeadline);
        form.add(Box.createRigidArea(new Dimension(0, 5)));
        form.add(spDeadline);
        form.add(Box.createRigidArea(new Dimension(0, 12)));
        form.add(lblPrioritas);
        form.add(Box.createRigidArea(new Dimension(0, 5)));
        form.add(cbPrioritas);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(btnTambah);
        
        JLabel listTitle = new JLabel("Daftar Tugas");
        listTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        listTitle.setForeground(BROWN);
        listTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        tugasListPanel = new JPanel();
        tugasListPanel.setBackground(BG);
        tugasListPanel.setLayout(new BoxLayout(tugasListPanel, BoxLayout.Y_AXIS));
        tugasListPanel.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        tugasListPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(form);
        content.add(Box.createRigidArea(new Dimension(0, 20)));
        content.add(listTitle);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(tugasListPanel);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // HALAMAN REMINDER
    // =====================================================
    private JPanel halamanReminder() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel content = new JPanel();
        content.setBackground(BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 20, 20, 20));

        JPanel form = buatCard();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Tambah Reminder");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(PINK);
        
        txtJudulReminder = buatPlaceholderField("Masukkan Judul Reminder");
        cbTugasReminder = new JComboBox<>();
        styleCombo(cbTugasReminder);

        JLabel lblTanggal = new JLabel("Pilih Tanggal Reminder");
        lblTanggal.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblTanggal.setForeground(TEXT_DARK);
        
        spReminderDate = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(spReminderDate, "dd MMMM yyyy");
        spReminderDate.setEditor(dateEditor);
        styleSpinner(spReminderDate);
        
        JLabel lblJam = new JLabel("Atur Jam Reminder");
        lblJam.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblJam.setForeground(TEXT_DARK);

        spReminderClock = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor clockEditor = new JSpinner.DateEditor(spReminderClock, "HH:mm");
        spReminderClock.setEditor(clockEditor);
        styleSpinner(spReminderClock);

        JButton btnTambah = new JButton("Tambah Reminder");
        styleButton(btnTambah, PINK, WHITE);
        btnTambah.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnTambah.addActionListener(e -> tambahReminder());

        form.add(title);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(txtJudulReminder);
        form.add(Box.createRigidArea(new Dimension(0, 12)));
        form.add(cbTugasReminder);
        form.add(Box.createRigidArea(new Dimension(0, 14)));
        form.add(lblTanggal);
        form.add(Box.createRigidArea(new Dimension(0, 6)));
        form.add(spReminderDate);
        form.add(Box.createRigidArea(new Dimension(0, 12)));
        form.add(lblJam);
        form.add(Box.createRigidArea(new Dimension(0, 6)));
        form.add(spReminderClock);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(btnTambah);

        JLabel listTitle = new JLabel("Daftar Reminder");
        listTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        listTitle.setForeground(TEXT_DARK);
        listTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        reminderListPanel = new JPanel();
        reminderListPanel.setBackground(BG);
        reminderListPanel.setLayout(new BoxLayout(reminderListPanel, BoxLayout.Y_AXIS));
        reminderListPanel.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        reminderListPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(form);
        content.add(Box.createRigidArea(new Dimension(0, 20)));
        content.add(listTitle);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(reminderListPanel);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }
    
    // =====================================================
    // HALAMAN JADWAL
    // =====================================================
    private JPanel halamanJadwal() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG);

        JPanel content = new JPanel();
        content.setBackground(BG);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(20, 20, 20, 20));
        content.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        content.setAlignmentX(Component.CENTER_ALIGNMENT);
        
        JPanel form = buatCard();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);
        form.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));

        JLabel title = new JLabel("Tambah Jadwal Kuliah");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(new Color(180, 140, 40));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        txtMataKuliah = buatPlaceholderField("Masukkan Mata Kuliah");
        txtHari = buatPlaceholderField("Masukkan Hari");
        txtJam = buatPlaceholderField("Masukkan Jam (contoh: 08.00 - 09.40)");
        txtRuangan = buatPlaceholderField("Masukkan Ruangan");
        txtDosen = buatPlaceholderField("Masukkan Nama Dosen");

        txtMataKuliah.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtHari.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtJam.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtRuangan.setAlignmentX(Component.CENTER_ALIGNMENT);
        txtDosen.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton btnTambah = new JButton("Tambah Jadwal");
        styleButton(btnTambah, SOFT_YELLOW, TEXT_DARK);
        btnTambah.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnTambah.addActionListener(e -> tambahJadwal());

        form.add(title);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(txtMataKuliah);
        form.add(Box.createRigidArea(new Dimension(0, 10)));
        form.add(txtHari);
        form.add(Box.createRigidArea(new Dimension(0, 10)));
        form.add(txtJam);
        form.add(Box.createRigidArea(new Dimension(0, 10)));
        form.add(txtRuangan);
        form.add(Box.createRigidArea(new Dimension(0, 10)));
        form.add(txtDosen);
        form.add(Box.createRigidArea(new Dimension(0, 15)));
        form.add(btnTambah);
        
        JLabel listTitle = new JLabel("Daftar Jadwal Kuliah");
        listTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        listTitle.setForeground(TEXT_DARK);
        listTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        listTitle.setHorizontalAlignment(SwingConstants.CENTER);

        jadwalListPanel = new JPanel();
        jadwalListPanel.setBackground(BG);
        jadwalListPanel.setLayout(new BoxLayout(jadwalListPanel, BoxLayout.Y_AXIS));
        jadwalListPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        jadwalListPanel.setMaximumSize(new Dimension(360, Integer.MAX_VALUE));
        
        content.add(form);
        content.add(Box.createRigidArea(new Dimension(0, 20)));
        content.add(listTitle);
        content.add(Box.createRigidArea(new Dimension(0, 10)));
        content.add(jadwalListPanel);
        
        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.setBackground(BG);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.anchor = GridBagConstraints.CENTER;
        gbc.fill = GridBagConstraints.NONE;

        centerWrapper.add(content, gbc);

        JScrollPane scroll = new JScrollPane(centerWrapper);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // =====================================================
    // DATABASE OPERATIONS TUGAS
    // =====================================================
    private void saveTugasToDB(Tugas t) {
        try {
            String sql = "INSERT INTO tugas (nama, mata_kuliah, deadline, prioritas, selesai, nim) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, t.getNama());
            ps.setString(2, t.getMataKuliah());
            ps.setString(3, t.getDeadline());
            ps.setString(4, t.getPrioritas());
            ps.setBoolean(5, t.isSelesai());
            ps.setString(6, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal simpan tugas: " + e.getMessage());
        }
    }

    private void updateTugasDiDB(Tugas t, String oldNama) {
        try {
            String sql = "UPDATE tugas SET nama=?, mata_kuliah=?, deadline=?, prioritas=?, selesai=? WHERE nama=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, t.getNama());
            ps.setString(2, t.getMataKuliah());
            ps.setString(3, t.getDeadline());
            ps.setString(4, t.getPrioritas());
            ps.setBoolean(5, t.isSelesai());
            ps.setString(6, oldNama);
            ps.setString(7, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal update tugas: " + e.getMessage());
        }
    }

    private void hapusTugasDariDB(Tugas t) {
        try {
            String sql = "DELETE FROM tugas WHERE nama=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, t.getNama());
            ps.setString(2, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal hapus tugas");
        }
    }

    private void loadTugasFromDB(String nim) {
        try {
            daftarTugas.clear();
            String sql = "SELECT * FROM tugas WHERE nim = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Tugas t = new Tugas(
                        rs.getString("nama"),
                        rs.getString("mata_kuliah"),
                        rs.getString("deadline"),
                        rs.getString("prioritas")
                );
                t.setSelesai(rs.getBoolean("selesai"));
                daftarTugas.add(t);
            }
        } catch (Exception e) {
            System.out.println("Gagal load tugas");
        }
    }

    private void tambahTugas() {
        try {
            String namaTugas = getRealText(txtNamaTugas, "Masukkan Nama Tugas");
            String mataKuliah = "";
            if (cbModul.getSelectedItem() != null) {
                mataKuliah = cbModul.getSelectedItem().toString();
            }

            String prioritas = cbPrioritas.getSelectedItem().toString();
            Date date = (Date) spDeadline.getValue();
            String deadline = new SimpleDateFormat("dd MMMM yyyy").format(date);
            
            if (namaTugas.isEmpty() || mataKuliah.isEmpty()) {
                throw new IllegalArgumentException("Nama tugas dan mata kuliah (dari jadwal) harus diisi!");
            }

            Tugas tugasBaru = new Tugas(namaTugas, mataKuliah, deadline, prioritas);
            daftarTugas.add(tugasBaru);
            sortTugasByDeadline();
            saveTugasToDB(tugasBaru);

            loadReminderFromDB(userLogin.getNim());

            refreshSemuaUI();

            txtNamaTugas.setText("Masukkan Nama Tugas");
            txtNamaTugas.setForeground(Color.GRAY);

            JOptionPane.showMessageDialog(this, "Tugas berhasil ditambahkan!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
        }
    }
    
    // =====================================================
    // DATABASE OPERATIONS REMINDER
    // =====================================================
    private void loadReminderFromDB(String nim) {
        try {
            daftarReminder.clear();
            String sql = "SELECT * FROM reminder WHERE nim = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                daftarReminder.add(new Reminder(
                        rs.getString("nama"),
                        rs.getString("tugas_terkait"),
                        rs.getString("waktu")
                ));
            }
        } catch (Exception e) {
            System.out.println("Gagal load reminder");
        }
    }    
    
    private void saveReminderToDB(Reminder r) {
        try {
            String sql = "INSERT INTO reminder (nama, tugas_terkait, waktu, nim) VALUES (?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, r.getNama());
            ps.setString(2, r.getTugasTerkait());
            ps.setString(3, r.getWaktu());
            ps.setString(4, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal simpan reminder");
        }
    }
    
    private void tambahReminder() {
        try {
            String judul = getRealText(txtJudulReminder, "Masukkan Judul Reminder");
            String tugas = cbTugasReminder.getSelectedItem() == null ? "" : cbTugasReminder.getSelectedItem().toString();

            Date tanggal = (Date) spReminderDate.getValue();
            Date jam = (Date) spReminderClock.getValue();
            String tanggalStr = new SimpleDateFormat("dd MMMM yyyy").format(tanggal);
            String jamStr = new SimpleDateFormat("HH:mm").format(jam);
            String waktu = tanggalStr + " " + jamStr;

            if (judul.isEmpty() || tugas.isEmpty()) {
                throw new IllegalArgumentException("Semua data reminder harus diisi!");
            }

            Reminder reminderBaru = new Reminder(judul, tugas, waktu);
            daftarReminder.add(reminderBaru);
            saveReminderToDB(reminderBaru);
            refreshSemuaUI();

            txtJudulReminder.setText("Masukkan Judul Reminder");
            txtJudulReminder.setForeground(Color.GRAY);

            JOptionPane.showMessageDialog(this, "Reminder berhasil ditambahkan!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
        }
    }
    
    private void updateTugasTerkaitDiReminderDB(String oldNama, String newNama) {
        try {
            String sql = "UPDATE reminder SET tugas_terkait=? WHERE tugas_terkait=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, newNama);
            ps.setString(2, oldNama);
            ps.setString(3, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal update tugas terkait di reminder: " + e.getMessage());
        }
    }
    
    private void hapusReminderTerkaitDiDB(String namaTugas) {
        try {
            String sql = "DELETE FROM reminder WHERE tugas_terkait=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, namaTugas);
            ps.setString(2, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal hapus reminder terkait: " + e.getMessage());
        }
    }

    // =====================================================
    // DATABASE OPERATIONS JADWAL
    // =====================================================
    private void loadJadwalFromDB(String nim) {
        try {
            daftarJadwal.clear();
            String sql = "SELECT * FROM jadwal WHERE nim = ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, nim);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                daftarJadwal.add(new JadwalKuliah(
                        rs.getString("mata_kuliah"),
                        rs.getString("hari"),
                        rs.getString("jam"),
                        rs.getString("ruangan"),
                        rs.getString("dosen")
                ));
            }
        } catch (Exception e) {
            System.out.println("Gagal load jadwal");
        }
    }
    
    private void saveJadwalToDB(JadwalKuliah j) {
        try {
            String sql = "INSERT INTO jadwal (mata_kuliah, hari, jam, ruangan, dosen, nim) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, j.getMataKuliah());
            ps.setString(2, j.getHari());
            ps.setString(3, j.getJam());
            ps.setString(4, j.getRuangan());
            ps.setString(5, j.getDosen());
            ps.setString(6, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal simpan jadwal");
        }
    }

    private void updateJadwalDiDB(JadwalKuliah j, String oldMk, String oldHari, String oldJam) {
        try {
            String sql = "UPDATE jadwal SET mata_kuliah=?, hari=?, jam=?, ruangan=?, dosen=? WHERE mata_kuliah=? AND hari=? AND jam=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, j.getMataKuliah());
            ps.setString(2, j.getHari());
            ps.setString(3, j.getJam());
            ps.setString(4, j.getRuangan());
            ps.setString(5, j.getDosen());
            ps.setString(6, oldMk);
            ps.setString(7, oldHari);
            ps.setString(8, oldJam);
            ps.setString(9, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal update jadwal");
        }
    }

    private void hapusJadwalDariDB(JadwalKuliah j) {
        try {
            String sql = "DELETE FROM jadwal WHERE mata_kuliah=? AND hari=? AND jam=? AND nim=?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, j.getMataKuliah());
            ps.setString(2, j.getHari());
            ps.setString(3, j.getJam());
            ps.setString(4, userLogin.getNim());
            ps.executeUpdate();
        } catch (Exception e) {
            System.out.println("Gagal hapus jadwal");
        }
    }
    
    private void tambahJadwal() {
        try {
            String mk = getRealText(txtMataKuliah, "Masukkan Mata Kuliah");
            String hari = getRealText(txtHari, "Masukkan Hari");
            String jam = getRealText(txtJam, "Masukkan Jam (contoh: 08.00 - 09.40)");
            String ruangan = getRealText(txtRuangan, "Masukkan Ruangan");
            String dosen = getRealText(txtDosen, "Masukkan Nama Dosen");
            
            if (mk.isEmpty() || hari.isEmpty() || jam.isEmpty() || ruangan.isEmpty() || dosen.isEmpty()) {
                throw new IllegalArgumentException("Semua data jadwal harus diisi!");
            }

            // [TAMBAHAN] Pengecekan duplikasi mata kuliah
            for (JadwalKuliah j : daftarJadwal) {
                if (j.getMataKuliah().equalsIgnoreCase(mk)) {
                    throw new IllegalArgumentException("Mata kuliah '" + mk + "' sudah ada di jadwal!");
                }
            }

            JadwalKuliah jadwalBaru = new JadwalKuliah(mk, hari, jam, ruangan, dosen);
            daftarJadwal.add(jadwalBaru);
            saveJadwalToDB(jadwalBaru);
            refreshSemuaUI();

            txtMataKuliah.setText("Masukkan Mata Kuliah");
            txtMataKuliah.setForeground(Color.GRAY);
            txtHari.setText("Masukkan Hari");
            txtHari.setForeground(Color.GRAY);
            txtJam.setText("Masukkan Jam (contoh: 08.00 - 09.40)");
            txtJam.setForeground(Color.GRAY);
            txtRuangan.setText("Masukkan Ruangan");
            txtRuangan.setForeground(Color.GRAY);
            txtDosen.setText("Masukkan Nama Dosen");
            txtDosen.setForeground(Color.GRAY);

            JOptionPane.showMessageDialog(this, "Jadwal kuliah berhasil ditambahkan!");

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Peringatan", JOptionPane.WARNING_MESSAGE);
        }
    }

    // =====================================================
    // EDIT & HAPUS
    // =====================================================
    private void tandaiTugasSelesai(Tugas tugas) {
        tugas.tandaiSelesai();
        updateTugasDiDB(tugas, tugas.getNama()); 
        loadReminderFromDB(userLogin.getNim());
        refreshSemuaUI();
    }

    private void editTugas(Tugas t) {
        JTextField namaField = new JTextField(t.getNama());
        JTextField mkField = new JTextField(t.getMataKuliah());
        JTextField deadlineField = new JTextField(t.getDeadline());
        JComboBox<String> prioritasBox = new JComboBox<>(new String[]{"Tinggi", "Sedang", "Rendah"});
        prioritasBox.setSelectedItem(t.getPrioritas());
        
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Nama Tugas:"));
        panel.add(namaField);
        panel.add(new JLabel("Mata Kuliah:"));
        panel.add(mkField);
        panel.add(new JLabel("Deadline:"));
        panel.add(deadlineField);
        panel.add(new JLabel("Prioritas:"));
        panel.add(prioritasBox);

        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Tugas", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String oldNama = t.getNama(); 
            String newNama = namaField.getText().trim(); 
           
            t.setNama(newNama);
            t.setMataKuliah(mkField.getText().trim());
            t.setDeadline(deadlineField.getText().trim());
            t.setPrioritas(prioritasBox.getSelectedItem().toString());
            
            updateTugasDiDB(t, oldNama);
            
            if (!oldNama.equals(newNama)) {
                updateTugasTerkaitDiReminderDB(oldNama, newNama);
                
                loadReminderFromDB(userLogin.getNim());
            }
            
            refreshSemuaUI();
            JOptionPane.showMessageDialog(this, "Tugas berhasil diupdate!");
        }
    }

    private void hapusTugas(Tugas t) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus tugas ini?\n(Reminder yang terkait juga akan otomatis terhapus)",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
                
        if (confirm == JOptionPane.YES_OPTION) {
            String namaTugas = t.getNama(); 

            daftarTugas.remove(t);
            hapusTugasDariDB(t);

            hapusReminderTerkaitDiDB(namaTugas);

            loadReminderFromDB(userLogin.getNim());
            
            refreshSemuaUI();
            JOptionPane.showMessageDialog(this, "Tugas dan reminder terkait berhasil dihapus!");
        }
    }

    private void editJadwal(JadwalKuliah j) {
        JTextField mkField = new JTextField(j.getMataKuliah());
        JTextField hariField = new JTextField(j.getHari());
        JTextField jamField = new JTextField(j.getJam());
        JTextField ruangField = new JTextField(j.getRuangan());
        JTextField dosenField = new JTextField(j.getDosen());
        
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Mata Kuliah:"));
        panel.add(mkField);
        panel.add(new JLabel("Hari:"));
        panel.add(hariField);
        panel.add(new JLabel("Jam:"));
        panel.add(jamField);
        panel.add(new JLabel("Ruangan:"));
        panel.add(ruangField);
        panel.add(new JLabel("Dosen:"));
        panel.add(dosenField);

        int result = JOptionPane.showConfirmDialog(this, panel, "Edit Jadwal", JOptionPane.OK_CANCEL_OPTION);
        
        if (result == JOptionPane.OK_OPTION) {
            String oldMk = j.getMataKuliah();
            String oldHari = j.getHari();
            String oldJam = j.getJam();

            String newMk = mkField.getText().trim();
            
            // [TAMBAHAN] Pengecekan duplikasi jika nama mata kuliah diubah
            if (!oldMk.equalsIgnoreCase(newMk)) {
                for (JadwalKuliah existing : daftarJadwal) {
                    if (existing.getMataKuliah().equalsIgnoreCase(newMk)) {
                        JOptionPane.showMessageDialog(this, "Mata kuliah '" + newMk + "' sudah ada di jadwal!", "Peringatan", JOptionPane.WARNING_MESSAGE);
                        return; // Batalkan proses edit
                    }
                }
            }

            j.setMataKuliah(newMk);
            j.setHari(hariField.getText().trim());
            j.setJam(jamField.getText().trim());
            j.setRuangan(ruangField.getText().trim());
            j.setDosen(dosenField.getText().trim());
            
            updateJadwalDiDB(j, oldMk, oldHari, oldJam);
            refreshSemuaUI();
            JOptionPane.showMessageDialog(this, "Jadwal berhasil diupdate!");
        }
    }

    private void hapusJadwal(JadwalKuliah j) {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Yakin ingin menghapus jadwal ini?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION);
                
        if (confirm == JOptionPane.YES_OPTION) {
            daftarJadwal.remove(j);
            hapusJadwalDariDB(j);
            refreshSemuaUI();
        }
    }

    // =====================================================
    // REFRESH UI
    // =====================================================
    private void refreshSemuaUI() {
        loadMatkulDariJadwal();
        refreshComboTugasReminder();
        refreshHome();
        refreshTugasUI();
        refreshReminderUI();
        refreshJadwalUI();

        if (userLogin != null && lblHomeHello != null) {
            lblHomeHello.setText("<html>Hello, <b>" + userLogin.getNama() + "</b></html>");
        }
    }
    
    private void refreshHome() {
        if (homeTaskPanel == null) return;
        homeTaskPanel.removeAll();

        sortTugasByPrioritas();

        int total = daftarTugas.size();
        int selesai = 0;
        int belum = 0;

        String keyword = "";
        if (txtCariTugasHome != null) {
            keyword = txtCariTugasHome.getText().trim().toLowerCase();
            if (keyword.equals("cari tugas...")) {
                keyword = "";
            }
        }

        boolean adaBelumSelesai = false;
        for (Tugas t : daftarTugas) {
            if (t.isSelesai()) {
                selesai++;
            } else {
                belum++;
            }

            boolean cocok = t.getNama().toLowerCase().contains(keyword)
                    ||
                    t.getMataKuliah().toLowerCase().contains(keyword);

            if (!t.isSelesai() && cocok) {
                adaBelumSelesai = true;
                homeTaskPanel.add(cardHomeTask(t));
                homeTaskPanel.add(Box.createRigidArea(new Dimension(0, 12)));
            }
        }

        if (lblTotalTugas != null) lblTotalTugas.setText(String.valueOf(total));
        if (lblTugasSelesai != null) lblTugasSelesai.setText(String.valueOf(selesai));
        if (lblTugasBelumSelesai != null) lblTugasBelumSelesai.setText(String.valueOf(belum));
        
        if (!adaBelumSelesai) {
            if (!keyword.isEmpty()) {
                homeTaskPanel.add(labelKosong("Tugas tidak ditemukan 🔍"));
            } else {
                homeTaskPanel.add(labelKosong("Yay! Semua tugas sudah selesai ✨"));
            }
        }

        homeTaskPanel.revalidate();
        homeTaskPanel.repaint();
    }
    
    private void updateGreeting() {
        if (userLogin != null && lblHomeHello != null) {
            lblHomeHello.setText("<html>Hello, <b>" + userLogin.getNama() + "</b></html>");
        }
    }

    private void refreshTugasUI() {
        sortTugasByPrioritas();
        if (tugasListPanel == null) return;
        tugasListPanel.removeAll();
        
        if (daftarTugas.isEmpty()) {
            tugasListPanel.add(labelKosong("Belum ada tugas."));
        } else {
             for (Tugas t : daftarTugas) {
                 tugasListPanel.add(cardTugas(t));
                 tugasListPanel.add(Box.createRigidArea(new Dimension(0, 10)));
             }
         }

        tugasListPanel.revalidate();
        tugasListPanel.repaint();
    }

    private void refreshReminderUI() {
        if (reminderListPanel == null) return;
        reminderListPanel.removeAll();

        if (daftarReminder.isEmpty()) {
            reminderListPanel.add(labelKosong("Belum ada reminder."));
        } else {
            for (Reminder r : daftarReminder) {
                reminderListPanel.add(cardReminder(r));
                reminderListPanel.add(Box.createRigidArea(new Dimension(0, 10)));
            }
        }

        reminderListPanel.revalidate();
        reminderListPanel.repaint();
    }

    private void refreshJadwalUI() {
        if (jadwalListPanel == null) return;
        jadwalListPanel.removeAll();

        if (daftarJadwal.isEmpty()) {
            jadwalListPanel.add(labelKosong("Belum ada jadwal kuliah."));
        } else {
            for (JadwalKuliah j : daftarJadwal) {
                jadwalListPanel.add(cardJadwal(j));
                jadwalListPanel.add(Box.createRigidArea(new Dimension(0, 10)));
            }
        }

        jadwalListPanel.revalidate();
        jadwalListPanel.repaint();
    }

    private void refreshComboTugasReminder() {
        if (cbTugasReminder == null) return;
        cbTugasReminder.removeAllItems();
        for (Tugas t : daftarTugas) {
            if (!t.isSelesai()) {
                cbTugasReminder.addItem(t.getNama());
            }
        }
    }

    // =====================================================
    // CARD COMPONENT UI
    // =====================================================
    private JPanel cardHomeTask(Tugas t) {
        JPanel card = buatCard();
        card.setLayout(new BorderLayout(15, 15));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        
        JLabel nama = new JLabel("<html><div style='width:180px;'>" + t.getNama() + "</div></html>");
        nama.setFont(new Font("SansSerif", Font.BOLD, 17));
        nama.setForeground(CORAL);
        
        JLabel mk = new JLabel("📘 " + t.getMataKuliah());
        mk.setFont(new Font("SansSerif", Font.PLAIN, 13));
        mk.setForeground(TEXT_SOFT);
        
        JLabel deadline = new JLabel("📅 Deadline: " + t.getDeadline());
        deadline.setFont(new Font("SansSerif", Font.PLAIN, 13));
        deadline.setForeground(TEXT_SOFT);
        
        JLabel prioritas = new JLabel("⚡ Prioritas: " + t.getPrioritas());
        prioritas.setFont(new Font("SansSerif", Font.BOLD, 12));
        prioritas.setForeground(new Color(190, 120, 30));

        left.add(nama);
        left.add(Box.createRigidArea(new Dimension(0, 8)));
        left.add(mk);
        left.add(Box.createRigidArea(new Dimension(0, 5)));
        left.add(deadline);
        left.add(Box.createRigidArea(new Dimension(0, 5)));
        left.add(prioritas);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));

        JButton btnDone = new JButton("Done");
        styleButtonSmall(btnDone, MINT, TEXT_DARK);
        btnDone.addActionListener(e -> tandaiTugasSelesai(t));

        right.add(Box.createVerticalGlue());
        right.add(btnDone);
        right.add(Box.createVerticalGlue());

        card.add(left, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);

        return card;
    }

    private JPanel cardTugas(Tugas t) {
        JPanel card = buatCard();
        card.setLayout(new BorderLayout(12, 12));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        
        JLabel nama = new JLabel("<html><div style='width:170px;'>" + t.getNama() + "</div></html>");
        nama.setFont(new Font("SansSerif", Font.BOLD, 16));
        nama.setForeground(CORAL);
        
        JLabel detail = new JLabel("<html><div style='width:170px;'>Mata Kuliah: " + t.getMataKuliah() +
                "<br>Deadline: " + t.getDeadline() +
                "<br>Prioritas: " + t.getPrioritas() + "</div></html>");
        detail.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detail.setForeground(TEXT_SOFT);

        JLabel status = new JLabel(t.isSelesai() ? "✔ Selesai" : "⏳ Belum selesai");
        status.setForeground(t.isSelesai() ? new Color(50, 160, 80) : new Color(210, 130, 20));
        status.setFont(new Font("SansSerif", Font.BOLD, 12));
        
        JLabel prioritas = new JLabel("⚡ " + t.getPrioritas());
        if (t.getPrioritas().equals("Tinggi")) {
            prioritas.setForeground(Color.RED);
        } else if (t.getPrioritas().equals("Sedang")) {
            prioritas.setForeground(new Color(255, 140, 0));
        } else {
            prioritas.setForeground(new Color(0, 128, 0));
        }

        left.add(nama);
        left.add(Box.createRigidArea(new Dimension(0, 6)));
        left.add(detail);
        left.add(Box.createRigidArea(new Dimension(0, 8)));
        left.add(status);
        left.add(Box.createRigidArea(new Dimension(0, 5)));
        left.add(prioritas);

        JPanel actionPanel = new JPanel(new GridLayout(3, 1, 5, 5));
        actionPanel.setOpaque(false);

        JButton btnDone = new JButton("Done");
        styleButtonSmall(btnDone, SOFT_YELLOW, TEXT_DARK);
        btnDone.setEnabled(!t.isSelesai());
        btnDone.addActionListener(e -> tandaiTugasSelesai(t));

        JButton btnEdit = new JButton("Edit");
        styleButtonSmall(btnEdit, MINT, TEXT_DARK);
        btnEdit.addActionListener(e -> editTugas(t));

        JButton btnDelete = new JButton("Hapus");
        styleButtonSmall(btnDelete, new Color(255, 180, 180), TEXT_DARK);
        btnDelete.addActionListener(e -> hapusTugas(t));

        actionPanel.add(btnDone);
        actionPanel.add(btnEdit);
        actionPanel.add(btnDelete);

        card.add(left, BorderLayout.CENTER);
        card.add(actionPanel, BorderLayout.EAST);

        return card;
    }

    private JPanel cardReminder(Reminder r) {
        JPanel card = buatCard(LAVENDER, TEXT_DARK);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel judul = new JLabel("<html><div style='width:250px;'>⏰ " + r.getNama() + "</div></html>");
        judul.setFont(new Font("SansSerif", Font.BOLD, 16));
        judul.setForeground(TEXT_DARK);
        
        JLabel detail = new JLabel("<html><div style='width:250px;'>Tugas: " + r.getTugasTerkait() +
                "<br>Waktu: " + r.getWaktu() + "</div></html>");
        detail.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detail.setForeground(TEXT_SOFT);

        card.add(judul);
        card.add(Box.createRigidArea(new Dimension(0, 8)));
        card.add(detail);

        return card;
    }

    private JPanel cardJadwal(JadwalKuliah j) {
        JPanel card = buatCard(PEACH, TEXT_DARK);
        card.setLayout(new BorderLayout(12, 12));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        
        JLabel mk = new JLabel("<html><div style='width:180px;'>📘 " + j.getMataKuliah() + "</div></html>");
        mk.setFont(new Font("SansSerif", Font.BOLD, 16));
        mk.setForeground(TEXT_DARK);
        
        JLabel detail = new JLabel("<html><div style='width:180px;'>Hari: " + j.getHari() +
                "<br>Jam: " + j.getJam() +
                "<br>Ruangan: " + j.getRuangan() +
                "<br>Dosen: " + j.getDosen() + "</div></html>");
        detail.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detail.setForeground(new Color(120, 85, 92));

        left.add(mk);
        left.add(Box.createRigidArea(new Dimension(0, 8)));
        left.add(detail);
        
        JPanel actionPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        actionPanel.setOpaque(false);

        JButton btnEdit = new JButton("Edit");
        styleButtonSmall(btnEdit, SOFT_YELLOW, TEXT_DARK);
        btnEdit.addActionListener(e -> editJadwal(j));

        JButton btnDelete = new JButton("Hapus");
        styleButtonSmall(btnDelete, new Color(255, 180, 180), TEXT_DARK);
        btnDelete.addActionListener(e -> hapusJadwal(j));

        actionPanel.add(btnEdit);
        actionPanel.add(btnDelete);
        
        card.add(left, BorderLayout.CENTER);
        card.add(actionPanel, BorderLayout.EAST);

        return card;
    }

    private JPanel cardStatistik(String judul, JLabel angkaLabel, Color bgColor) {
        JPanel card = roundedPanel(bgColor, 25);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(15, 10, 15, 10));

        angkaLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        angkaLabel.setForeground(TEXT_DARK);
        angkaLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblJudul = new JLabel(judul);
        lblJudul.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblJudul.setForeground(TEXT_SOFT);
        lblJudul.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(Box.createVerticalGlue());
        card.add(angkaLabel);
        card.add(Box.createRigidArea(new Dimension(0, 5)));
        card.add(lblJudul);
        card.add(Box.createVerticalGlue());

        return card;
    }

    // =====================================================
    // PROFILE
    // =====================================================
    private void showProfileDialog() {
        if (userLogin == null) {
            JOptionPane.showMessageDialog(this, "Belum ada user login.");
            return;
        }

        String info = "👤 Nama : " + userLogin.getNama() +
                "\n🆔 NIM   : " + userLogin.getNim() +
                "\n\nPilih aksi di bawah ini:";
        
        Object[] options = {"Logout", "Tutup"};
        int pilih = JOptionPane.showOptionDialog(
                this, info, "Profile User",
                JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE, null, options, options[1]
        );
        
        if (pilih == 0) {
            userLogin = null;
            appLayout.show(appPanel, "AWAL");
        }
    }

    // =====================================================
    // KOMPONEN BANTUAN UI
    // =====================================================
    private JPanel buatCard() {
        return buatCard(CARD, TEXT_DARK);
    }

    private JPanel buatCard(Color bgColor, Color textColor) {
        JPanel card = roundedPanel(bgColor, 28);
        card.setBorder(new CompoundBorder(
                new EmptyBorder(0, 0, 0, 0),
                new EmptyBorder(18, 18, 18, 18)
        ));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 9999));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private JPanel roundedPanel(Color bg, int radius) {
        return new RoundedPanel(bg, radius);
    }

    private JPanel roundedPanel(Color bg, int tl, int tr, int bl, int br) {
        return new RoundedPanel(bg, tl, tr, bl, br);
    }

    private JLabel labelKosong(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.ITALIC, 14));
        lbl.setForeground(TEXT_SOFT);
        return lbl;
    }

    private JTextField buatPlaceholderField(String placeholder) {
        JTextField tf = new JTextField(placeholder);
        tf.setForeground(Color.GRAY);
        tf.setMaximumSize(new Dimension(320, 48));
        tf.setPreferredSize(new Dimension(320, 48));
        tf.setFont(new Font("SansSerif", Font.PLAIN, 14));
        tf.setBorder(new CompoundBorder(
                new LineBorder(new Color(255, 220, 228), 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        tf.setBackground(Color.WHITE);

        tf.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent evt) {
                if (tf.getText().equals(placeholder)) {
                    tf.setText("");
                    tf.setForeground(Color.BLACK);
                }
            }
            public void focusLost(FocusEvent evt) {
                if (tf.getText().trim().isEmpty()) {
                    tf.setText(placeholder);
                    tf.setForeground(Color.GRAY);
                }
            }
        });
        return tf;
    }

    private JPasswordField buatPlaceholderPassword(String placeholder) {
        JPasswordField pf = new JPasswordField(placeholder);
        pf.setEchoChar((char) 0);
        pf.setForeground(Color.GRAY);
        pf.setMaximumSize(new Dimension(320, 48));
        pf.setPreferredSize(new Dimension(320, 48));
        pf.setFont(new Font("SansSerif", Font.PLAIN, 14));
        pf.setBorder(new CompoundBorder(
                new LineBorder(new Color(255, 220, 228), 1, true),
                new EmptyBorder(12, 14, 12, 14)
        ));
        pf.setBackground(Color.WHITE);

        pf.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent evt) {
                String text = new String(pf.getPassword());
                if (text.equals(placeholder)) {
                    pf.setText("");
                    pf.setForeground(Color.BLACK);
                    pf.setEchoChar('*');
                }
            }
            public void focusLost(FocusEvent evt) {
                String text = new String(pf.getPassword());
                if (text.trim().isEmpty()) {
                    pf.setText(placeholder);
                    pf.setForeground(Color.GRAY);
                    pf.setEchoChar((char) 0);
                }
            }
        });
        return pf;
    }

    private String getRealText(JTextField tf, String placeholder) {
        String text = tf.getText().trim();
        return text.equals(placeholder) ? "" : text;
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBorder(new EmptyBorder(12, 18, 12, 18));
        btn.setMaximumSize(new Dimension(320, 48));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleButtonSmall(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBorder(new EmptyBorder(10, 14, 10, 14));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private JButton navButton(String icon, String text) {
        JButton btn = new JButton();
        btn.setLayout(new BorderLayout()); 
        btn.setFocusPainted(false);
        btn.setBackground(WHITE);
        btn.setBorder(new CompoundBorder(
                new LineBorder(new Color(255, 220, 228), 1, true),
                new EmptyBorder(5, 0, 5, 0)
        ));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JLabel lblIcon = new JLabel(icon, SwingConstants.CENTER);
        lblIcon.setFont(new Font("SansSerif", Font.PLAIN, 18));
        lblIcon.setForeground(TEXT_DARK);

        JLabel lblText = new JLabel(text, SwingConstants.CENTER);
        lblText.setFont(new Font("SansSerif", Font.BOLD, 11));
        lblText.setForeground(TEXT_DARK);

        btn.add(lblIcon, BorderLayout.CENTER);
        btn.add(lblText, BorderLayout.SOUTH);

        return btn;
    }

    private void styleCombo(JComboBox<?> combo) {
        combo.setMaximumSize(new Dimension(320, 48));
        combo.setPreferredSize(new Dimension(320, 48));
        combo.setFont(new Font("SansSerif", Font.PLAIN, 14));
        combo.setBackground(Color.WHITE);
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setMaximumSize(new Dimension(320, 48));
        spinner.setPreferredSize(new Dimension(320, 48));
        spinner.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            JFormattedTextField tf = ((JSpinner.DefaultEditor) editor).getTextField();
            tf.setHorizontalAlignment(JTextField.LEFT);
            tf.setBorder(new EmptyBorder(10, 10, 10, 10));
        }
    }

    // =====================================================
    // SIMPAN/LOAD USER
    // =====================================================
    private void loadUsersFromDB() {
        try {
            String sql = "SELECT * FROM mahasiswa";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            while (rs.next()) {
                daftarUser.add(new Mahasiswa(
                        rs.getString("nim"),
                        rs.getString("nama"),
                        rs.getString("password")
                ));
            }
        } catch (Exception e) {
            System.out.println("Gagal load user");
        }
    }
    
    private void saveUserToDB(Mahasiswa m) {
        try {
            String sql = "INSERT INTO mahasiswa (nim, nama, password) VALUES (?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, m.getNim());
            ps.setString(2, m.getNama());
            ps.setString(3, m.getPassword());
            ps.executeUpdate();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Gagal simpan user: " + e.getMessage());
        }
    }
    
    // =====================================================
    // REMINDER CHECKER (NOTIFIKASI)
    // =====================================================
    private void startReminderChecker() {
        // Timer mengecek setiap 10.000 milidetik (10 detik)
        Timer timer = new Timer(10000, e -> {
            // Jika belum ada user yang login atau daftar reminder kosong, hentikan pengecekan
            if (userLogin == null || daftarReminder.isEmpty()) return;

            // Ambil waktu saat ini dengan format yang persis sama dengan yang disimpan
            String currentTime = new SimpleDateFormat("dd MMMM yyyy HH:mm").format(new Date());

            for (Reminder r : daftarReminder) {
                // Jika waktunya sama dan belum pernah dimunculkan notifikasinya
                if (r.getWaktu().equals(currentTime) && !r.isNotified()) {
                    
                    r.setNotified(true); // Tandai agar tidak muncul terus-menerus
                    
                    // Mainkan bunyi 'beep' sistem
                    Toolkit.getDefaultToolkit().beep(); 
                    
                    // Tampilkan Pop-Up Notifikasi
                    JOptionPane.showMessageDialog(this,
                            "Waktunya Mengerjakan Tugas! ⏰\n\n" +
                            "Judul Reminder: " + r.getNama() + "\n" +
                            "Tugas Terkait: " + r.getTugasTerkait(),
                            "ASTRA Notification",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        });
        timer.start();
    }

    // =====================================================
    // CUSTOM ROUNDED PANEL
    // =====================================================
    static class RoundedPanel extends JPanel {
        private Color backgroundColor;
        private int radius;
        private int tl, tr, bl, br;

        public RoundedPanel(Color bg, int radius) {
            this.backgroundColor = bg;
            this.radius = radius;
            this.tl = this.tr = this.bl = this.br = radius;
            setOpaque(false);
        }

        public RoundedPanel(Color bg, int tl, int tr, int bl, int br) {
            this.backgroundColor = bg;
            this.tl = tl;
            this.tr = tr;
            this.bl = bl;
            this.br = br;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);

            int w = getWidth();
            int h = getHeight();
            g2.fillRoundRect(0, 0, w, h, Math.max(tl, tr), Math.max(bl, br));
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new TUGASAKHIR().setVisible(true);
        });
    }
}