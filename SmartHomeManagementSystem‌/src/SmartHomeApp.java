import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Smart home management demo built with Swing + Oracle JDBC.
 * 左侧菜单 + HTML 头部，看板/设备/房间 CRUD。支持筛选、分页、行内编辑/删除。
 */
public class SmartHomeApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new SmartHomeApp().createAndShow();
        });
    }

    private void createAndShow() {
        JFrame frame = new JFrame("Smart Home Manager");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setSize(1200, 780);
        frame.setLocationRelativeTo(null);

        DeviceDAO deviceDAO = new DeviceDAO();
        RoomDAO roomDAO = new RoomDAO();

        JPanel menuPanel = buildMenuPanel();
        CardLayout cardLayout = new CardLayout();
        JPanel content = new JPanel(cardLayout);
        DevicePanel devicePanel = new DevicePanel(deviceDAO, roomDAO);
        RoomPanel roomPanel = new RoomPanel(roomDAO);
        DashboardPanel dashboardPanel = new DashboardPanel(deviceDAO, roomDAO);
        content.add(dashboardPanel, "看板");
        content.add(devicePanel, "设备管理");
        content.add(roomPanel, "房间管理");

        JList<String> menu = new JList<>(new String[]{"看板", "设备管理", "房间管理"});
        menu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        menu.setSelectedIndex(0);
        menu.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 14));
        menu.setBackground(new Color(25, 29, 40));
        menu.setForeground(Color.WHITE);
        menu.setSelectionBackground(new Color(49, 122, 255));
        menu.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                cardLayout.show(content, menu.getSelectedValue());
                if ("看板".equals(menu.getSelectedValue())) {
                    dashboardPanel.refresh();
                }
            }
        });
        menuPanel.add(menu, BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, menuPanel, content);
        splitPane.setDividerLocation(200);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(null);

        frame.getContentPane().add(splitPane);
        frame.setVisible(true);
        dashboardPanel.refresh();
    }

    private JPanel buildMenuPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));
        panel.setBackground(new Color(25, 29, 40));

        JLabel title = new JLabel("智能家居", SwingConstants.CENTER);
        title.setForeground(new Color(209, 217, 230));
        title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 18));
        title.setBorder(new EmptyBorder(10, 0, 14, 0));
        panel.add(title, BorderLayout.NORTH);
        return panel;
    }
}

class Db {
    private static final String PROP_FILE = "database.properties";
    private static String url = "jdbc:oracle:thin: @db.freesql.com:1521/19c_fy05s";
    private static String user = "SQL_3135697598_SCHEMA_JYCCJ";
    private static String password = "6VRMOG68H3HQ#9Q0FC3KT7L2eRLIYM";
    private static String driver = "oracle.jdbc.OracleDriver";

    static {
        loadProps();
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, "请确保已把 ojdbc jar 加入运行时classpath\n" + e.getMessage());
        }
    }

    private static void loadProps() {
        Path path = Path.of(PROP_FILE);
        if (!Files.exists(path)) {
            return; // keep defaults
        }
        java.util.Properties p = new java.util.Properties();
        try (FileInputStream fis = new FileInputStream(path.toFile())) {
            p.load(fis);
            url = p.getProperty("url", url);
            user = p.getProperty("user", user);
            password = p.getProperty("password", password);
            driver = p.getProperty("driver", driver);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "读取数据库配置失败，使用默认配置。\n" + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }
}

class Device {
    int id;
    String name;
    String roomName;
    Integer roomId;
    String type;
    String status;
    String brand;
    String model;
    Timestamp lastActive;
    Double energy;
}

class Room {
    int id;
    String name;
    Integer floor;
    Double area;
    String purpose;
}
class DeviceDAO {
    public List<Device> listDevices() throws SQLException {
        List<Device> devices = new ArrayList<>();
        String sql = "SELECT d.ID, d.NAME, d.ROOM_ID, r.ROOM_NAME, d.DEVICE_TYPE, d.STATUS, d.BRAND, d.MODEL, d.LAST_ACTIVE_AT, d.ENERGY_WATT " +
                "FROM DEVICES d LEFT JOIN ROOMS r ON d.ROOM_ID = r.ID ORDER BY d.ID";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Device d = new Device();
                d.id = rs.getInt("ID");
                d.name = rs.getString("NAME");
                d.roomId = rs.getInt("ROOM_ID");
                if (rs.wasNull()) d.roomId = null;
                d.roomName = rs.getString("ROOM_NAME");
                d.type = rs.getString("DEVICE_TYPE");
                d.status = rs.getString("STATUS");
                d.brand = rs.getString("BRAND");
                d.model = rs.getString("MODEL");
                d.lastActive = rs.getTimestamp("LAST_ACTIVE_AT");
                d.energy = rs.getDouble("ENERGY_WATT");
                if (rs.wasNull()) d.energy = null;
                devices.add(d);
            }
        }
        return devices;
    }

    public int addDevice(String name, Integer roomId, String type, String status, String brand, String model, Double energy) throws SQLException {
        String sql = "INSERT INTO DEVICES (ID, NAME, ROOM_ID, DEVICE_TYPE, STATUS, BRAND, MODEL, LAST_ACTIVE_AT, ENERGY_WATT) " +
                "VALUES (DEVICES_SEQ.NEXTVAL, ?, ?, ?, ?, ?, ?, SYSTIMESTAMP, ?)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, new String[]{"ID"})) {
            ps.setString(1, name);
            if (roomId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, roomId);
            }
            ps.setString(3, type);
            ps.setString(4, status);
            ps.setString(5, brand);
            ps.setString(6, model);
            if (energy == null) {
                ps.setNull(7, Types.NUMERIC);
            } else {
                ps.setDouble(7, energy);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        return -1;
    }

    public int updateDevice(int id, String name, Integer roomId, String type, String status, String brand, String model, Double energy) throws SQLException {
        String sql = "UPDATE DEVICES SET NAME=?, ROOM_ID=?, DEVICE_TYPE=?, STATUS=?, BRAND=?, MODEL=?, ENERGY_WATT=? WHERE ID=?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            if (roomId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, roomId);
            }
            ps.setString(3, type);
            ps.setString(4, status);
            ps.setString(5, brand);
            ps.setString(6, model);
            if (energy == null) {
                ps.setNull(7, Types.NUMERIC);
            } else {
                ps.setDouble(7, energy);
            }
            ps.setInt(8, id);
            return ps.executeUpdate();
        }
    }

    public int deleteDevice(int id) throws SQLException {
        String sql = "DELETE FROM DEVICES WHERE ID=?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    public List<Device> recent(int limit) throws SQLException {
        List<Device> devices = new ArrayList<>();
        String sql = "SELECT * FROM (SELECT d.ID, d.NAME, r.ROOM_NAME, d.STATUS, d.LAST_ACTIVE_AT " +
                "FROM DEVICES d LEFT JOIN ROOMS r ON d.ROOM_ID = r.ID ORDER BY d.LAST_ACTIVE_AT DESC NULLS LAST) WHERE ROWNUM <= ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Device d = new Device();
                    d.id = rs.getInt("ID");
                    d.name = rs.getString("NAME");
                    d.roomName = rs.getString("ROOM_NAME");
                    d.status = rs.getString("STATUS");
                    d.lastActive = rs.getTimestamp("LAST_ACTIVE_AT");
                    devices.add(d);
                }
            }
        }
        return devices;
    }
}

class RoomDAO {
    public List<Room> listRooms() throws SQLException {
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT ID, ROOM_NAME, FLOOR, AREA, PURPOSE FROM ROOMS ORDER BY ID";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Room r = new Room();
                r.id = rs.getInt("ID");
                r.name = rs.getString("ROOM_NAME");
                r.floor = rs.getInt("FLOOR");
                if (rs.wasNull()) r.floor = null;
                r.area = rs.getDouble("AREA");
                if (rs.wasNull()) r.area = null;
                r.purpose = rs.getString("PURPOSE");
                rooms.add(r);
            }
        }
        return rooms;
    }

    public int addRoom(String name, Integer floor, Double area, String purpose) throws SQLException {
        String sql = "INSERT INTO ROOMS (ID, ROOM_NAME, FLOOR, AREA, PURPOSE, CREATED_AT) VALUES (ROOMS_SEQ.NEXTVAL, ?, ?, ?, ?, SYSDATE)";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, new String[]{"ID"})) {
            ps.setString(1, name);
            if (floor == null) ps.setNull(2, Types.INTEGER);
            else ps.setInt(2, floor);
            if (area == null) ps.setNull(3, Types.NUMERIC);
            else ps.setDouble(3, area);
            ps.setString(4, purpose);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        return -1;
    }

    public int updateRoom(int id, String name, Integer floor, Double area, String purpose) throws SQLException {
        String sql = "UPDATE ROOMS SET ROOM_NAME=?, FLOOR=?, AREA=?, PURPOSE=? WHERE ID=?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            if (floor == null) ps.setNull(2, Types.INTEGER);
            else ps.setInt(2, floor);
            if (area == null) ps.setNull(3, Types.NUMERIC);
            else ps.setDouble(3, area);
            ps.setString(4, purpose);
            ps.setInt(5, id);
            return ps.executeUpdate();
        }
    }

    public int deleteRoom(int id) throws SQLException {
        String sql = "DELETE FROM ROOMS WHERE ID=?";
        try (Connection conn = Db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }
}
class DevicePanel extends JPanel {
    private final DeviceDAO deviceDAO;
    private final RoomDAO roomDAO;
    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField nameFilter = new JTextField(12);
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{"全部", "ONLINE", "OFFLINE", "FAULT", "STANDBY"});
    private final JLabel statsLabel = new JLabel();
    private final JLabel pageLabel = new JLabel();
    private final JButton prevBtn = new JButton("上一页");
    private final JButton nextBtn = new JButton("下一页");
    private final List<Device> cache = new ArrayList<>();
    private final List<Device> pageItems = new ArrayList<>();
    private int pageSize = 8;
    private int page = 0;
    private final SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");

    DevicePanel(DeviceDAO deviceDAO, RoomDAO roomDAO) {
        this.deviceDAO = deviceDAO;
        this.roomDAO = roomDAO;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        add(buildTop(), BorderLayout.NORTH);

        String[] cols = {"ID", "名称", "房间", "类型", "状态", "品牌", "型号", "能耗W", "活跃时间", "操作"};
        this.model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 9;
            }
        };
        this.table = new JTable(model);
        this.table.setRowHeight(28);
        this.table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        installActionColumn();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("设备列表"));
        add(scroll, BorderLayout.CENTER);

        refreshData();
    }

    private JComponent buildTop() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JPanel header = new JPanel(new BorderLayout());
        JLabel title = new JLabel("设备管理");
        title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 18));
        header.add(title, BorderLayout.WEST);
        statsLabel.setFont(new Font("Microsoft YaHei UI", Font.PLAIN, 12));
        statsLabel.setForeground(new Color(80, 90, 110));
        header.add(statsLabel, BorderLayout.EAST);
        panel.add(header, BorderLayout.NORTH);
        panel.add(buildFilters(), BorderLayout.SOUTH);
        return panel;
    }

    private JComponent buildFilters() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        left.add(new JLabel("名称:"));
        left.add(nameFilter);
        left.add(new JLabel("状态:"));
        left.add(statusFilter);
        JButton queryBtn = new JButton("查询");
        queryBtn.addActionListener(e -> { page = 0; applyFilter(); });
        JButton resetBtn = new JButton("重置");
        resetBtn.addActionListener(e -> { nameFilter.setText(""); statusFilter.setSelectedIndex(0); page = 0; applyFilter(); });
        JButton addBtn = new JButton("新增设备");
        addBtn.addActionListener(e -> showDeviceDialog(null));
        left.add(queryBtn);
        left.add(resetBtn);
        left.add(addBtn);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        prevBtn.addActionListener(e -> { if (page > 0) { page--; applyFilter(); } });
        nextBtn.addActionListener(e -> { page++; applyFilter(); });
        right.add(prevBtn);
        right.add(nextBtn);
        right.add(pageLabel);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(left, BorderLayout.WEST);
        wrap.add(right, BorderLayout.EAST);
        return wrap;
    }

    private void installActionColumn() {
        TableColumn col = table.getColumnModel().getColumn(9);
        col.setCellRenderer(new ActionCellRenderer());
        col.setCellEditor(new ActionCellEditor());
        col.setPreferredWidth(120);
    }

    private void refreshData() {
        try {
            cache.clear();
            cache.addAll(deviceDAO.listDevices());
            page = 0;
            applyFilter();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "加载数据失败: " + ex.getMessage());
        }
    }

    private void applyFilter() {
        String keyword = nameFilter.getText().trim().toLowerCase();
        String status = (String) statusFilter.getSelectedItem();
        List<Device> filtered = new ArrayList<>();
        int online = 0, offline = 0, fault = 0;
        for (Device d : cache) {
            if ("ONLINE".equalsIgnoreCase(d.status)) online++;
            else if ("OFFLINE".equalsIgnoreCase(d.status)) offline++;
            else if ("FAULT".equalsIgnoreCase(d.status)) fault++;
            if (!keyword.isEmpty() && (d.name == null || !d.name.toLowerCase().contains(keyword))) continue;
            if (!"全部".equals(status) && d.status != null && !d.status.equalsIgnoreCase(status)) continue;
            filtered.add(d);
        }
        int total = filtered.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        if (page >= totalPages) page = totalPages - 1;
        int from = page * pageSize;
        int to = Math.min(from + pageSize, total);
        pageItems.clear();
        if (from < to) pageItems.addAll(filtered.subList(from, to));

        model.setRowCount(0);
        for (Device d : pageItems) {
            String room = d.roomName != null ? d.roomName + (d.roomId != null ? "(" + d.roomId + ")" : "") : (d.roomId == null ? "-" : String.valueOf(d.roomId));
            String last = d.lastActive == null ? "-" : fmt.format(d.lastActive);
            model.addRow(new Object[]{d.id, d.name, room, d.type, d.status, d.brand, d.model, d.energy, last, "操作"});
        }
        pageLabel.setText("第 " + (page + 1) + " / " + totalPages + " 页 (" + total + " 条)");
        prevBtn.setEnabled(page > 0);
        nextBtn.setEnabled(page + 1 < totalPages);
        statsLabel.setText("总数:" + cache.size() + " 在线:" + online + " 离线:" + offline + " 故障:" + fault);
    }

    private void showDeviceDialog(Device device) {
        boolean isNew = device == null;
        Device target = isNew ? new Device() : device;
        JDialog dialog = new JDialog((Frame) null, isNew ? "新增设备" : "编辑设备", true);
        dialog.setSize(420, 380);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0;
        JTextField nameField = new JTextField(isNew ? "" : target.name, 18);
        JTextField roomField = new JTextField(target.roomId == null ? "" : target.roomId.toString(), 8);
        JTextField typeField = new JTextField(isNew ? "" : target.type, 12);
        JComboBox<String> statusBox = new JComboBox<>(new String[]{"ONLINE", "OFFLINE", "FAULT", "STANDBY"});
        if (target.status != null) statusBox.setSelectedItem(target.status);
        JTextField brandField = new JTextField(isNew ? "" : target.brand, 12);
        JTextField modelField = new JTextField(isNew ? "" : target.model, 12);
        JTextField energyField = new JTextField(target.energy == null ? "" : target.energy.toString(), 8);

        addField(dialog, c, "名称", nameField);
        addField(dialog, c, "房间ID", roomField);
        addField(dialog, c, "类型", typeField);
        addField(dialog, c, "状态", statusBox);
        addField(dialog, c, "品牌", brandField);
        addField(dialog, c, "型号", modelField);
        addField(dialog, c, "能耗W", energyField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("保存");
        JButton cancel = new JButton("取消");
        btns.add(ok); btns.add(cancel);
        c.gridx = 0; c.gridy++; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        dialog.add(btns, c);

        ok.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                if (name.isEmpty()) throw new IllegalArgumentException("名称必填");
                Integer roomId = roomField.getText().isBlank() ? null : Integer.parseInt(roomField.getText().trim());
                String type = typeField.getText().trim();
                String status = (String) statusBox.getSelectedItem();
                String brand = brandField.getText().trim();
                String mdl = modelField.getText().trim();
                Double energy = energyField.getText().isBlank() ? null : Double.parseDouble(energyField.getText().trim());
                if (isNew) {
                    int newId = deviceDAO.addDevice(name, roomId, type, status, brand, mdl, energy);
                    JOptionPane.showMessageDialog(dialog, "新增成功，ID=" + newId);
                } else {
                    deviceDAO.updateDevice(target.id, name, roomId, type, status, brand, mdl, energy);
                    JOptionPane.showMessageDialog(dialog, "更新成功");
                }
                dialog.dispose();
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "保存失败: " + ex.getMessage());
            }
        });
        cancel.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private void addField(Container parent, GridBagConstraints c, String label, JComponent comp) {
        c.gridx = 0; c.gridwidth = 1; parent.add(new JLabel(label + "："), c);
        c.gridx = 1; comp.setPreferredSize(new Dimension(180, 26)); parent.add(comp, c);
        c.gridy++;
    }

    private void deleteDevice(int id) {
        int confirm = JOptionPane.showConfirmDialog(this, "确认删除设备 " + id + " ?", "确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            deviceDAO.deleteDevice(id);
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage());
        }
    }

    private class ActionCellRenderer extends JPanel implements TableCellRenderer {
        ActionCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 6, 2));
            add(makeLabel("编辑"));
            add(makeLabel("删除"));
        }
        private JLabel makeLabel(String text) {
            JLabel l = new JLabel(text);
            l.setOpaque(true);
            l.setBackground(new Color(237, 242, 255));
            l.setForeground(new Color(55, 76, 128));
            l.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            return l;
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    private class ActionCellEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        private int editingRow = -1;
        ActionCellEditor() {
            JButton edit = new JButton("编辑");
            JButton del = new JButton("删除");
            edit.addActionListener(e -> {
                if (editingRow >= 0 && editingRow < pageItems.size()) {
                    showDeviceDialog(pageItems.get(editingRow));
                }
            });
            del.addActionListener(e -> {
                if (editingRow >= 0 && editingRow < pageItems.size()) {
                    deleteDevice(pageItems.get(editingRow).id);
                }
            });
            panel.add(edit);
            panel.add(del);
        }
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.editingRow = row;
            return panel;
        }
        @Override
        public Object getCellEditorValue() { return null; }
    }
}
class RoomPanel extends JPanel {
    private final RoomDAO roomDAO;
    private final DefaultTableModel model;
    private final JTable table;
    private final JTextField nameFilter = new JTextField(12);
    private final JLabel pageLabel = new JLabel();
    private final JButton prevBtn = new JButton("上一页");
    private final JButton nextBtn = new JButton("下一页");
    private final List<Room> cache = new ArrayList<>();
    private final List<Room> pageItems = new ArrayList<>();
    private int pageSize = 8;
    private int page = 0;

    RoomPanel(RoomDAO roomDAO) {
        this.roomDAO = roomDAO;
        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));
        add(buildTop(), BorderLayout.NORTH);

        this.model = new DefaultTableModel(new String[]{"ID", "房间名", "楼层", "面积", "用途", "操作"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return column == 5;
            }
        };
        this.table = new JTable(model);
        this.table.setRowHeight(26);
        installActionColumn();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("房间列表"));
        add(scroll, BorderLayout.CENTER);

        refreshData();
    }

    private JComponent buildTop() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        JLabel title = new JLabel("房间管理");
        title.setFont(new Font("Microsoft YaHei UI", Font.BOLD, 18));
        panel.add(title, BorderLayout.NORTH);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        left.add(new JLabel("名称:"));
        left.add(nameFilter);
        JButton queryBtn = new JButton("查询");
        queryBtn.addActionListener(e -> { page = 0; applyFilter(); });
        JButton resetBtn = new JButton("重置");
        resetBtn.addActionListener(e -> { nameFilter.setText(""); page = 0; applyFilter(); });
        JButton addBtn = new JButton("新增房间");
        addBtn.addActionListener(e -> showRoomDialog(null));
        left.add(queryBtn);
        left.add(resetBtn);
        left.add(addBtn);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        prevBtn.addActionListener(e -> { if (page > 0) { page--; applyFilter(); } });
        nextBtn.addActionListener(e -> { page++; applyFilter(); });
        right.add(prevBtn);
        right.add(nextBtn);
        right.add(pageLabel);

        JPanel filterWrap = new JPanel(new BorderLayout());
        filterWrap.add(left, BorderLayout.WEST);
        filterWrap.add(right, BorderLayout.EAST);
        panel.add(filterWrap, BorderLayout.SOUTH);
        return panel;
    }

    private void installActionColumn() {
        TableColumn col = table.getColumnModel().getColumn(5);
        col.setCellRenderer(new ActionCellRenderer());
        col.setCellEditor(new ActionCellEditor());
        col.setPreferredWidth(120);
    }

    private void refreshData() {
        try {
            cache.clear();
            cache.addAll(roomDAO.listRooms());
            page = 0;
            applyFilter();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "加载房间失败: " + ex.getMessage());
        }
    }

    private void applyFilter() {
        String keyword = nameFilter.getText().trim().toLowerCase();
        List<Room> filtered = new ArrayList<>();
        for (Room r : cache) {
            if (!keyword.isEmpty() && (r.name == null || !r.name.toLowerCase().contains(keyword))) continue;
            filtered.add(r);
        }
        int total = filtered.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
        if (page >= totalPages) page = totalPages - 1;
        int from = page * pageSize;
        int to = Math.min(from + pageSize, total);
        pageItems.clear();
        if (from < to) pageItems.addAll(filtered.subList(from, to));

        model.setRowCount(0);
        for (Room r : pageItems) {
            model.addRow(new Object[]{r.id, r.name, r.floor, r.area, r.purpose, "操作"});
        }
        pageLabel.setText("第 " + (page + 1) + " / " + totalPages + " 页 (" + total + " 条)");
        prevBtn.setEnabled(page > 0);
        nextBtn.setEnabled(page + 1 < totalPages);
    }

    private void showRoomDialog(Room room) {
        boolean isNew = room == null;
        Room target = isNew ? new Room() : room;
        JDialog dialog = new JDialog((Frame) null, isNew ? "新增房间" : "编辑房间", true);
        dialog.setSize(380, 320);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0;
        JTextField nameField = new JTextField(isNew ? "" : target.name, 16);
        JTextField floorField = new JTextField(target.floor == null ? "" : target.floor.toString(), 8);
        JTextField areaField = new JTextField(target.area == null ? "" : target.area.toString(), 8);
        JTextField purposeField = new JTextField(isNew ? "" : target.purpose, 16);

        addField(dialog, c, "房间名", nameField);
        addField(dialog, c, "楼层", floorField);
        addField(dialog, c, "面积", areaField);
        addField(dialog, c, "用途", purposeField);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("保存");
        JButton cancel = new JButton("取消");
        btns.add(ok); btns.add(cancel);
        c.gridx = 0; c.gridy++; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL;
        dialog.add(btns, c);

        ok.addActionListener(e -> {
            try {
                String name = nameField.getText().trim();
                if (name.isEmpty()) throw new IllegalArgumentException("房间名必填");
                Integer floor = floorField.getText().isBlank() ? null : Integer.parseInt(floorField.getText().trim());
                Double area = areaField.getText().isBlank() ? null : Double.parseDouble(areaField.getText().trim());
                String purpose = purposeField.getText().trim();
                if (isNew) {
                    int newId = roomDAO.addRoom(name, floor, area, purpose);
                    JOptionPane.showMessageDialog(dialog, "新增成功，ID=" + newId);
                } else {
                    roomDAO.updateRoom(target.id, name, floor, area, purpose);
                    JOptionPane.showMessageDialog(dialog, "更新成功");
                }
                dialog.dispose();
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "保存失败: " + ex.getMessage());
            }
        });
        cancel.addActionListener(e -> dialog.dispose());
        dialog.setVisible(true);
    }

    private void addField(Container parent, GridBagConstraints c, String label, JComponent comp) {
        c.gridx = 0; c.gridwidth = 1; parent.add(new JLabel(label + "："), c);
        c.gridx = 1; comp.setPreferredSize(new Dimension(160, 26)); parent.add(comp, c);
        c.gridy++;
    }

    private void deleteRoom(int id) {
        int confirm = JOptionPane.showConfirmDialog(this, "确认删除房间 " + id + " ?", "确认", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            roomDAO.deleteRoom(id);
            refreshData();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "删除失败: " + ex.getMessage());
        }
    }

    private class ActionCellRenderer extends JPanel implements TableCellRenderer {
        ActionCellRenderer() {
            setLayout(new FlowLayout(FlowLayout.CENTER, 6, 2));
            add(makeLabel("编辑"));
            add(makeLabel("删除"));
        }
        private JLabel makeLabel(String text) {
            JLabel l = new JLabel(text);
            l.setOpaque(true);
            l.setBackground(new Color(237, 242, 255));
            l.setForeground(new Color(55, 76, 128));
            l.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
            return l;
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            return this;
        }
    }

    private class ActionCellEditor extends AbstractCellEditor implements javax.swing.table.TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        private int editingRow = -1;
        ActionCellEditor() {
            JButton edit = new JButton("编辑");
            JButton del = new JButton("删除");
            edit.addActionListener(e -> {
                if (editingRow >= 0 && editingRow < pageItems.size()) {
                    showRoomDialog(pageItems.get(editingRow));
                }
            });
            del.addActionListener(e -> {
                if (editingRow >= 0 && editingRow < pageItems.size()) {
                    deleteRoom(pageItems.get(editingRow).id);
                }
            });
            panel.add(edit);
            panel.add(del);
        }
        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.editingRow = row;
            return panel;
        }
        @Override
        public Object getCellEditorValue() { return null; }
    }
}
class DashboardPanel extends JPanel {
    private final DeviceDAO deviceDAO;
    private final RoomDAO roomDAO;
    private final JEditorPane htmlPane = new JEditorPane();

    DashboardPanel(DeviceDAO deviceDAO, RoomDAO roomDAO) {
        this.deviceDAO = deviceDAO;
        this.roomDAO = roomDAO;
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(16, 16, 16, 16));
        htmlPane.setEditable(false);
        htmlPane.setContentType("text/html");
        htmlPane.setBorder(BorderFactory.createEmptyBorder());
        add(new JScrollPane(htmlPane), BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            List<Device> devices = deviceDAO.listDevices();
            List<Room> rooms = roomDAO.listRooms();
            int online = 0, offline = 0, fault = 0, standby = 0;
            for (Device d : devices) {
                if ("ONLINE".equalsIgnoreCase(d.status)) online++;
                else if ("OFFLINE".equalsIgnoreCase(d.status)) offline++;
                else if ("FAULT".equalsIgnoreCase(d.status)) fault++;
                else standby++;
            }
            StringBuilder html = new StringBuilder();
            html.append("<html><body style='font-family:Segoe UI,Microsoft YaHei;font-size:14px;color:#152238;background:#f5f7fb;padding:12px;'>");
            html.append("<div style='display:flex;justify-content:space-between;align-items:center;'>");
            html.append("<div><div style='font-size:22px;font-weight:bold;color:#1c7ed6;'>智能家居数据看板</div>");
            html.append("<div style='color:#4a5568;'>左侧菜单切换模块，保持 Oracle CRUD 演示</div></div>");
            html.append("<div style='color:#4a5568;'>").append(new java.util.Date()).append("</div></div>");

            html.append("<div style='display:grid;grid-template-columns:repeat(4,1fr);gap:12px;margin-top:14px;'>");
            html.append(metricCard("设备总数", String.valueOf(devices.size()), "#1c7ed6"));
            html.append(metricCard("在线", String.valueOf(online), "#21c48d"));
            html.append(metricCard("离线", String.valueOf(offline), "#e55353"));
            html.append(metricCard("故障", String.valueOf(fault), "#f0ad4e"));
            html.append(metricCard("待机", String.valueOf(standby), "#7c3aed"));
            html.append(metricCard("房间数", String.valueOf(rooms.size()), "#0ea5e9"));
            html.append("</div>");

            html.append("<div style='margin-top:16px;background:white;border:1px solid #e4ecf8;border-radius:10px;padding:12px;box-shadow:0 2px 8px rgba(0,0,0,0.05);'>");
            html.append("<div style='font-weight:bold;color:#2d3748;margin-bottom:10px;'>最近活跃</div>");
            html.append("<table style='width:100%;border-collapse:collapse;'>");
            html.append("<tr style='background:#f5f8fd;color:#4a5568;'><th style='text-align:left;padding:6px;border-bottom:1px solid #eaeff7;'>ID</th><th style='text-align:left;padding:6px;border-bottom:1px solid #eaeff7;'>名称</th><th style='text-align:left;padding:6px;border-bottom:1px solid #eaeff7;'>房间</th><th style='text-align:left;padding:6px;border-bottom:1px solid #eaeff7;'>状态</th><th style='text-align:left;padding:6px;border-bottom:1px solid #eaeff7;'>活跃时间</th></tr>");
            SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");
            for (Device d : deviceDAO.recent(6)) {
                html.append("<tr><td style='padding:6px;border-bottom:1px solid #f1f3f8;'>").append(d.id).append("</td>");
                html.append("<td style='padding:6px;border-bottom:1px solid #f1f3f8;'>").append(escape(d.name)).append("</td>");
                html.append("<td style='padding:6px;border-bottom:1px solid #f1f3f8;'>").append(escape(d.roomName == null ? "-" : d.roomName)).append("</td>");
                html.append("<td style='padding:6px;border-bottom:1px solid #f1f3f8;'>").append(escape(d.status)).append("</td>");
                html.append("<td style='padding:6px;border-bottom:1px solid #f1f3f8;'>").append(d.lastActive == null ? "-" : fmt.format(d.lastActive)).append("</td></tr>");
            }
            html.append("</table></div>");

            html.append("</body></html>");
            htmlPane.setText(html.toString());
            htmlPane.setCaretPosition(0);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "看板刷新失败: " + e.getMessage());
        }
    }

    private String metricCard(String title, String value, String color) {
        return "<div style='background:white;border:1px solid #e4ecf8;border-radius:10px;padding:12px;box-shadow:0 2px 8px rgba(0,0,0,0.05);'>" +
                "<div style='color:#4a5568;font-size:13px;'>" + title + "</div>" +
                "<div style='font-size:22px;font-weight:bold;color:" + color + ";'>" + value + "</div></div>";
    }

    private String escape(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
