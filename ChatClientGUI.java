import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ChatClientGUI {
    private static final Color BACKGROUND = new Color(30, 30, 46);
    private static final Color PANEL = new Color(24, 24, 37);
    private static final Color INPUT_BG = new Color(49, 50, 68);
    private static final Color TEXT_COLOR = new Color(205, 214, 244);
    private static final Color GRAY = new Color(127, 132, 156);
    private static final Color ACCENT = new Color(203, 166, 247);
    private static final Color MY_COLOR = new Color(245, 194, 231);

    private static final Color[] NAME_COLORS = {
            new Color(137, 180, 250),
            new Color(166, 227, 161),
            new Color(250, 179, 135),
            new Color(249, 226, 175),
            new Color(148, 226, 213),
            new Color(243, 139, 168),
            new Color(116, 199, 236)
    };

    private static JTextPane chatPane;
    private static JTextField inputField;
    private static PrintWriter out;
    private static String name;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : "localhost";
        int port = 9000;

        name = JOptionPane.showInputDialog(null, "Введите ваше имя:", "Вход в чат", JOptionPane.PLAIN_MESSAGE);
        if (name == null || name.isBlank()) {
            return;
        }

        BufferedReader in;
        try {
            Socket socket = new Socket(host, port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "Не удалось подключиться к серверу.\nЗапущен ли ChatServer?",
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingUtilities.invokeLater(() -> createWindow());

        Thread receiver = new Thread(() -> {
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    addMessage(line);
                }
            } catch (IOException e) {
            }
            addMessage("Соединение с сервером закрыто");
        });
        receiver.setDaemon(true);
        receiver.start();
    }

    private static void createWindow() {
        JFrame frame = new JFrame("Чат - " + name);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(440, 620);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND);

        JLabel header = new JLabel("  Чат  |  " + name);
        header.setFont(new Font("Segoe UI", Font.BOLD, 18));
        header.setForeground(ACCENT);
        header.setOpaque(true);
        header.setBackground(PANEL);
        header.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));

        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setBackground(BACKGROUND);
        chatPane.setMargin(new Insets(12, 12, 12, 12));
        JScrollPane scrollPane = new JScrollPane(chatPane);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getViewport().setBackground(BACKGROUND);

        inputField = new JTextField();
        inputField.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        inputField.setForeground(TEXT_COLOR);
        inputField.setBackground(INPUT_BG);
        inputField.setCaretColor(TEXT_COLOR);
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JButton sendButton = new JButton("Отправить");
        sendButton.setFont(new Font("Segoe UI", Font.BOLD, 14));
        sendButton.setBackground(ACCENT);
        sendButton.setForeground(PANEL);
        sendButton.setFocusPainted(false);
        sendButton.setOpaque(true);
        sendButton.setBorderPainted(false);
        sendButton.setPreferredSize(new Dimension(110, 40));

        JPanel bottomPanel = new JPanel(new BorderLayout(8, 0));
        bottomPanel.setBackground(PANEL);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        bottomPanel.add(inputField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        frame.add(header, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);
        frame.add(bottomPanel, BorderLayout.SOUTH);

        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());

        frame.setVisible(true);
        inputField.requestFocus();
    }

    private static void sendMessage() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) {
            return;
        }
        out.println(name + ": " + text);
        addMessage("Вы: " + text);
        inputField.setText("");
    }

    private static Color colorFor(String author) {
        if (author.equals("Вы")) {
            return MY_COLOR;
        }
        return NAME_COLORS[Math.abs(author.hashCode()) % NAME_COLORS.length];
    }

    private static SimpleAttributeSet makeStyle(Color color, boolean bold, int size) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        StyleConstants.setFontFamily(style, "Segoe UI");
        StyleConstants.setFontSize(style, size);
        return style;
    }

    private static void addMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            StyledDocument doc = chatPane.getStyledDocument();
            String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            int separator = message.indexOf(": ");
            try {
                if (separator > 0) {
                    String author = message.substring(0, separator);
                    String text = message.substring(separator + 2);
                    doc.insertString(doc.getLength(), time + "  ", makeStyle(GRAY, false, 12));
                    doc.insertString(doc.getLength(), author, makeStyle(colorFor(author), true, 15));
                    doc.insertString(doc.getLength(), ":  " + text + "\n\n", makeStyle(TEXT_COLOR, false, 15));
                } else {
                    doc.insertString(doc.getLength(), message + "\n\n", makeStyle(GRAY, false, 13));
                }
            } catch (BadLocationException e) {
            }
            chatPane.setCaretPosition(doc.getLength());
        });
    }
}
