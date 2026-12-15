package simpleblockchain;

import java.awt.*;
import java.nio.file.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

public class BlockchainGUI extends JFrame {
    List<Block> chain = new ArrayList<>();
    private final JPanel cards = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
    private final JLabel status = new JLabel();
    private final JTextField input = new JTextField(13);
    private final JSpinner difficulty = new JSpinner(new SpinnerNumberModel(4, 1, 6, 1));
    private final JButton mine = new JButton("Добавить блок");
    private final JButton load = new JButton("Загрузить JSON");
    private final JFileChooser chooser = new JFileChooser();

    public BlockchainGUI() {
        super("SimpleBlockchain — проверка цепочки");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controls.add(new JLabel("Данные"));
        controls.add(input);
        controls.add(new JLabel("Сложность"));
        controls.add(difficulty);
        controls.add(mine);
        JButton validate = new JButton("Проверить");
        JButton save = new JButton("Сохранить JSON");
        controls.add(validate);
        controls.add(save);
        controls.add(load);
        add(controls, BorderLayout.NORTH);
        add(new JScrollPane(cards));
        status.setBorder(BorderFactory.createEmptyBorder(5, 12, 8, 12));
        add(status, BorderLayout.SOUTH);
        mine.addActionListener(e -> mine());
        validate.addActionListener(e -> refresh());
        save.addActionListener(e -> file(true));
        load.addActionListener(e -> file(false));
        chooser.setSelectedFile(new java.io.File("blockchain.json"));
        chain.add(Block.mine("0", "Начальный блок", 3));
        refresh();
        setSize(900, 315);
    }
    private void mine() {
        String data = input.getText().strip();
        if (data.isEmpty()) { status.setText("Введите данные нового блока"); return; }
        String previous = chain.get(chain.size()-1).hash();
        int level = (Integer)difficulty.getValue();
        mine.setEnabled(false);
        load.setEnabled(false);
        status.setText("Идёт майнинг…");
        new SwingWorker<Block,Void>() {
            protected Block doInBackground() { return Block.mine(previous, data, level); }
            protected void done() {
                try { chain.add(get()); if (input.getText().strip().equals(data)) input.setText(""); refresh(); }
                catch (Exception e) { status.setText("Ошибка майнинга: " + e.getMessage()); }
                finally { mine.setEnabled(true); load.setEnabled(true); }
            }
        }.execute();
    }
    private void file(boolean saving) {
        int answer = saving ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (answer != JFileChooser.APPROVE_OPTION) return;
        Path path = chooser.getSelectedFile().toPath();
        try {
            if (saving) {
                if (!path.toString().toLowerCase().endsWith(".json")) path = Path.of(path + ".json");
                if (Files.exists(path) && JOptionPane.showConfirmDialog(this, "Заменить файл?", "Сохранение", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                Files.writeString(path, ChainJson.encode(chain));
                status.setText("Сохранено: " + path.getFileName());
            } else {
                chain = ChainJson.decode(Files.readString(path));
                refresh();
            }
        } catch (Exception ex) { JOptionPane.showMessageDialog(this, ex.getMessage(), "Ошибка JSON", JOptionPane.ERROR_MESSAGE); }
    }
    private String shortHash(String hash) {
        return hash.length() <= 16 ? hash : hash.substring(0,8) + "…" + hash.substring(hash.length()-6);
    }
    void refresh() {
        cards.removeAll();
        int broken = Block.firstInvalid(chain);
        for (int i = 0; i < chain.size(); i++) {
            Block b = chain.get(i);
            boolean valid = broken < 0 || i < broken;
            String label = valid ? "верен" : i == broken ? "изменён" : "связь нарушена";
            Color color = valid ? new Color(32,106,65) : new Color(163,42,42);
            JPanel card = new JPanel(new GridLayout(0,1,1,4));
            card.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(color), "Блок " + i + " · " + label));
            card.setBackground(valid ? new Color(232,246,236) : new Color(253,230,230));
            JTextField field = new JTextField(b.data(), 16);
            JButton apply = new JButton("Применить изменение");
            int index = i;
            apply.addActionListener(e -> { chain.set(index,b.edit(field.getText())); refresh(); });
            field.addActionListener(e -> apply.doClick());
            card.add(field);
            card.add(apply);
            card.add(new JLabel("Сложность " + b.difficulty() + "   nonce " + b.nonce()));
            JLabel prev = new JLabel("Пред. " + shortHash(b.previousHash()));
            JLabel hash = new JLabel("Хеш   " + shortHash(b.hash()));
            String tip = "<html>" + Instant.ofEpochMilli(b.timeStamp()) + "<br>previousHash: " + b.previousHash() + "<br>hash: " + b.hash() + "</html>";
            prev.setToolTipText(tip); hash.setToolTipText(tip); card.setToolTipText(tip);
            card.add(prev); card.add(hash);
            if (i > 0) cards.add(new JLabel("→"));
            cards.add(card);
        }
        status.setText(broken < 0 ? "Цепочка верна · блоков: " + chain.size() : "Проверка не пройдена · первый нарушенный блок: " + broken);
        cards.revalidate();
        cards.repaint();
    }
    public static void main(String[] args) { SwingUtilities.invokeLater(() -> new BlockchainGUI().setVisible(true)); }
}
