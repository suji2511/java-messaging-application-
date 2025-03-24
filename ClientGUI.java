import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javax.swing.*;

public class ClientGUI extends JFrame {
    private JTextArea textArea;
    private JTextField messageField;
    private JButton sendButton, getMembersButton, quitButton;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private String userId;
    private boolean isConnected = false;
    private DefaultListModel<String> memberListModel;
    private JList<String> memberList;

    public ClientGUI() {
        setTitle("Java Chat Client");
        setSize(700, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Menu bar
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem connectItem = new JMenuItem("Connect");
        JMenuItem disconnectItem = new JMenuItem("Disconnect");
        JMenuItem exitItem = new JMenuItem("Exit");

        fileMenu.add(connectItem);
        fileMenu.add(disconnectItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);

        connectItem.addActionListener(e -> connectToServer());
        disconnectItem.addActionListener(e -> disconnect());
        exitItem.addActionListener(e -> System.exit(0));

        setJMenuBar(menuBar);

        // Chat area
        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        add(scrollPane, BorderLayout.CENTER);

        // Member list panel on the right
        memberListModel = new DefaultListModel<>();
        memberList = new JList<>(memberListModel);
        memberList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        memberList.setFixedCellWidth(150);
        memberList.setBorder(BorderFactory.createTitledBorder("Members"));

        memberList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String selected = memberList.getSelectedValue();
                    if (selected != null && !selected.equals(userId)) {
                        sendPrivateMessageTo(selected);
                    }
                }
            }
        });

        add(new JScrollPane(memberList), BorderLayout.EAST);

        // Input panel
        JPanel inputPanel = new JPanel(new BorderLayout());
        messageField = new JTextField();
        messageField.addActionListener(e -> sendMessage());
        inputPanel.add(messageField, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        sendButton = new JButton("Send");
        getMembersButton = new JButton("Get Members");
        quitButton = new JButton("Quit");

        buttonPanel.add(sendButton);
        buttonPanel.add(getMembersButton);
        buttonPanel.add(quitButton);
        inputPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(inputPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendMessage());
        getMembersButton.addActionListener(e -> requestMembers());
        quitButton.addActionListener(e -> {
            disconnect();
            System.exit(0);
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnect();
            }
        });

        SwingUtilities.invokeLater(this::connectToServer); // <- Added to prompt user for IP/Port/ID on launch

        setVisible(true);
    }

    private void connectToServer() {
        try {
            if (isConnected) {
                appendToChat("Already connected to server.");
                return;
            }

            String serverIP = JOptionPane.showInputDialog(this, "Enter server IP:", "localhost");
            if (serverIP == null) return;

            String portStr = JOptionPane.showInputDialog(this, "Enter port:", "12345");
            if (portStr == null) return;

            int port = Integer.parseInt(portStr);
            userId = JOptionPane.showInputDialog(this, "Enter your ID:");
            if (userId == null || userId.trim().isEmpty()) {
                appendToChat("Error: User ID cannot be empty.");
                return;
            }

            socket = new Socket(serverIP, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            isConnected = true;
            appendToChat("Connected to server at " + serverIP + ":" + port);
            setTitle("Java Chat Client - " + userId);

            new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        final String message = line;

                        if (message.startsWith(MessageFactory.HEARTBEAT_PREFIX)) {
                            continue;
                        } else if (message.startsWith(MessageFactory.MEMBERS_PREFIX)) {
                            String members = message.substring(MessageFactory.MEMBERS_PREFIX.length());
                            SwingUtilities.invokeLater(() -> updateMemberList(members));
                        } else if (message.startsWith(MessageFactory.SYSTEM_PREFIX)) {
                            String systemMsg = message.substring(MessageFactory.SYSTEM_PREFIX.length());
                            SwingUtilities.invokeLater(() -> appendToChat("[SYSTEM] " + systemMsg));
                        } else if (message.startsWith(MessageFactory.PRIVATE_PREFIX)) {
                            String[] parts = message.substring(MessageFactory.PRIVATE_PREFIX.length()).split("\\|", 3);
                            if (parts.length == 3) {
                                String senderId = parts[0];
                                String content = parts[2];
                                SwingUtilities.invokeLater(() -> appendToChat("[PRIVATE from " + senderId + "]: " + content));
                            }
                        } else {
                            SwingUtilities.invokeLater(() -> appendToChat(message));
                        }
                    }
                } catch (IOException e) {
                    if (isConnected) {
                        SwingUtilities.invokeLater(() -> appendToChat("Disconnected from server: " + e.getMessage()));
                        isConnected = false;
                    }
                }
            }).start();

            String prompt = in.readLine();
            appendToChat(prompt);
            out.println(userId);

            SwingUtilities.invokeLater(() -> {
                try {
                    Thread.sleep(500);
                    requestMembers();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

        } catch (Exception e) {
            appendToChat("Failed to connect to server: " + e.getMessage());
            isConnected = false;
        }
    }

    private void disconnect() {
        if (!isConnected) return;
        try {
            isConnected = false;
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            appendToChat("Disconnected from server.");
            memberListModel.clear();
        } catch (IOException e) {
            appendToChat("Error during disconnect: " + e.getMessage());
        }
    }

    private void sendMessage() {
        String msg = messageField.getText().trim();
        if (isConnected && !msg.isEmpty()) {
            out.println(MessageFactory.BROADCAST_PREFIX + msg);
            messageField.setText("");
        } else if (!isConnected) {
            appendToChat("Not connected to server!");
        }
    }

    private void requestMembers() {
        if (isConnected) {
            out.println("GET_MEMBERS");
        } else {
            appendToChat("Cannot request members: Not connected to server.");
        }
    }

    private void updateMemberList(String members) {
        memberListModel.clear();
        if (!members.isEmpty()) {
            String[] memberArray = members.split(",");
            for (String member : memberArray) {
                String memberId = member.split("\\s+")[0];
                if (!memberId.equals(userId)) {
                    memberListModel.addElement(memberId);
                }
            }
        }
    }

    private void sendPrivateMessageTo(String recipientId) {
        String message = JOptionPane.showInputDialog(this, "Message to " + recipientId + ":");
        if (message != null && !message.trim().isEmpty()) {
            out.println(MessageFactory.PRIVATE_PREFIX + recipientId + "|" + message);
            appendToChat("[PRIVATE to " + recipientId + "]: " + message);
        }
    }

    private void appendToChat(String message) {
        String timestamp = "[" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "] ";
        textArea.append(timestamp + message + "\n");
        textArea.setCaretPosition(textArea.getDocument().getLength());
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(ClientGUI::new);
    }
}