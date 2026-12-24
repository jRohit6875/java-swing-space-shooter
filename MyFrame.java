import java.io.File;
import javax.swing.*;

public class MyFrame extends JFrame {

    private final MyPanel gamePanel;

    public MyFrame() {
        setTitle("Space Shooter Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        gamePanel = new MyPanel();
        add(gamePanel);

        setupMenuBar();

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        // 1. File / Game Menu
        JMenu gameMenu = new JMenu("Game");
        
        JMenuItem saveItem = new JMenuItem("Save Game");
        saveItem.addActionListener(e -> {
            if (gamePanel.isInStartScreen()) {
                JOptionPane.showMessageDialog(this, "Start a game before saving!");
                return;
            }
            gamePanel.setPaused(true);
            gamePanel.saveGame("gamesave.dat");
            JOptionPane.showMessageDialog(this, "Game Saved Successfully!");
        });

        JMenuItem loadItem = new JMenuItem("Load Game");
        loadItem.addActionListener(e -> {
            File f = new File("gamesave.dat");
            if (!f.exists()) {
                JOptionPane.showMessageDialog(this, "No saved game file found!");
                return;
            }
            gamePanel.setPaused(true);
            gamePanel.loadGame("gamesave.dat");
            JOptionPane.showMessageDialog(this, "Game Loaded!");
        });

        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> System.exit(0));

        gameMenu.add(saveItem);
        gameMenu.add(loadItem);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        // 2. Options / Control Menu
        JMenu controlMenu = new JMenu("Controls");

        JMenuItem pauseItem = new JMenuItem("Pause / Resume");
        pauseItem.addActionListener(e -> {
            if (!gamePanel.isInStartScreen()) {
                gamePanel.togglePause();
            }
        });

        JMenuItem restartItem = new JMenuItem("Restart Game");
        restartItem.addActionListener(e -> {
            if (gamePanel.isInStartScreen()) return;
            int confirm = JOptionPane.showConfirmDialog(this, "Restart current game?", "Restart", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                gamePanel.resetGame();
            }
        });

        controlMenu.add(pauseItem);
        controlMenu.add(restartItem);

        // 3. Help Menu
        JMenu helpMenu = new JMenu("Help");

        JMenuItem howToPlayItem = new JMenuItem("How to Play");
        howToPlayItem.addActionListener(e -> {
            gamePanel.setPaused(true);
            gamePanel.showHelpDialog(this);
        });

        JMenuItem aboutItem = new JMenuItem("About");
        aboutItem.addActionListener(e -> {
            gamePanel.setPaused(true);
            JOptionPane.showMessageDialog(this, "Space Shooter v2.5\nCreated with Java Swing & Graphics2D.", "About", JOptionPane.INFORMATION_MESSAGE);
        });

        helpMenu.add(howToPlayItem);
        helpMenu.add(aboutItem);

        // Auto-pause listener when accessing top menus during gameplay
        javax.swing.event.MenuListener autoPause = new javax.swing.event.MenuListener() {
            @Override
            public void menuSelected(javax.swing.event.MenuEvent e) {
                if (!gamePanel.isInStartScreen()) {
                    gamePanel.setPaused(true);
                }
            }
            @Override public void menuDeselected(javax.swing.event.MenuEvent e) {}
            @Override public void menuCanceled(javax.swing.event.MenuEvent e) {}
        };

        gameMenu.addMenuListener(autoPause);
        controlMenu.addMenuListener(autoPause);
        helpMenu.addMenuListener(autoPause);

        menuBar.add(gameMenu);
        menuBar.add(controlMenu);
        menuBar.add(helpMenu);

        setJMenuBar(menuBar);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(MyFrame::new);
    }
}