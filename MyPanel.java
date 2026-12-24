import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.*;

public class MyPanel extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PANEL_WIDTH = 800;
    private static final int PANEL_HEIGHT = 600;
    private static final String HIGH_SCORE_FILE = "highscore.txt";
    private static final String SAVE_FILE = "gamesave.dat";

    // Images
    private final Image background, user, enemy, boss, userMissile, enemyMissile, bossMissile, heart, astronaut;

    // Game Metrics & Screens
    private int score = 0;
    private int highScore = 0;
    private int life = 3;
    private final int maxLife = 5; 
    private boolean inStartScreen = true;
    private boolean isPaused = false;
    private boolean isGameOver = false;
    private boolean isVictory = false;

    // Player State
    private int userX = 370;
    private int userY = 500;
    private int currentUserHealth = 100;
    private final int userMaxHealth = 100;
    private boolean isDead = false;
    private boolean isInvulnerable = false;
    private boolean playerFlickerVisible = true;

    // Start Screen UI Components
    private final JButton startNewGameBtn = new JButton("Start Game");
    private final JButton loadSavedGameBtn = new JButton("Load Game");
    private final JButton helpBtn = new JButton("How to Play");
    private final JButton startQuitBtn = new JButton("Quit Game");

    // End Game Overlay UI Buttons
    private final JButton restartBtn = new JButton("Restart Game");
    private final JButton endExitBtn = new JButton("Exit Game");

    // Floating text notification structure
    private static class FloatingText {
        String text;
        int x, y;
        long spawnTime;

        FloatingText(String text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.spawnTime = System.currentTimeMillis();
        }
    }
    private final List<FloatingText> floatingTexts = new ArrayList<>();

    // Dynamic Wave Entities
    private static class EnemyEntity implements Serializable {
        private static final long serialVersionUID = 1L;
        int x, y;
        int speedX, speedY;
        int health, maxHealth;
        boolean alive;
        long lastDirChange;
        int moveInterval;
        long lastFireTime;
        int fireInterval;

        EnemyEntity(int x, int y, int health) {
            this.x = x;
            this.y = y;
            this.health = health;
            this.maxHealth = health;
            this.alive = true;
            this.lastDirChange = System.currentTimeMillis();
            this.moveInterval = 1500 + (int) (Math.random() * 1500);
            this.lastFireTime = System.currentTimeMillis() + (int)(Math.random() * 1000);
            this.fireInterval = 1500 + (int)(Math.random() * 1500);
            randomizeSpeed();
        }

        public void randomizeSpeed() {
            int[] choices = {-2, -1, 1, 2};
            this.speedX = choices[(int) (Math.random() * choices.length)];
            this.speedY = choices[(int) (Math.random() * choices.length)];
        }
    }

    private static class BossEntity implements Serializable {
        private static final long serialVersionUID = 1L;
        double x, y; // Using double for smooth vector movement
        int targetX, targetY;
        double speed;
        int health, maxHealth;
        long lastDirChange;
        int moveInterval;
        long lastFireTime;
        int fireInterval;
        boolean alive;

        BossEntity(int x, int y, int health) {
            this.x = x;
            this.y = y;
            this.targetX = x;
            this.targetY = y;
            this.speed = 2.5;
            this.health = health;
            this.maxHealth = health;
            this.alive = true;
            this.lastDirChange = 0;
            this.moveInterval = 2000;
            this.lastFireTime = System.currentTimeMillis();
            this.fireInterval = 1200 + (int)(Math.random() * 800);
        }
    }

    private final List<EnemyEntity> enemiesList = new ArrayList<>();
    
    // Boss Queue Management (Spawns ONE Boss at a time)
    private final List<BossEntity> bossQueue = new ArrayList<>();
    private BossEntity activeBoss = null;
    private int totalBossesInWave = 0;
    private int currentBossNumber = 0;
    private boolean isFirstBossWave = true;

    // Missiles
    private static class Missile implements Serializable {
        private static final long serialVersionUID = 1L;
        int x, y, damage;
        boolean isBossMissile;

        Missile(int x, int y, int damage, boolean isBossMissile) {
            this.x = x;
            this.y = y;
            this.damage = damage;
            this.isBossMissile = isBossMissile;
        }
    }

    private final List<Missile> userMissiles = new ArrayList<>();
    private final List<Missile> enemyMissiles = new ArrayList<>();

    // Cooldown Flags
    private boolean canUserFire = true;

    private boolean isBossWave = false;
    private boolean isGlitching = false;
    private boolean glitchFlickerVisible = true;

    private final Random random = new Random();
    private boolean up, down, left, right, fire;

    public MyPanel() {
        setLayout(null);

        background = new ImageIcon("space.png").getImage().getScaledInstance(800, 600, Image.SCALE_SMOOTH);
        user = new ImageIcon("userRocket.png").getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
        enemy = new ImageIcon("enemy.png").getImage().getScaledInstance(60, 60, Image.SCALE_SMOOTH);
        boss = new ImageIcon("boss.png").getImage().getScaledInstance(90, 90, Image.SCALE_SMOOTH);
        userMissile = new ImageIcon("userMissile.png").getImage().getScaledInstance(20, 20, Image.SCALE_SMOOTH);
        enemyMissile = new ImageIcon("enemyMissile.png").getImage().getScaledInstance(20, 20, Image.SCALE_SMOOTH);
        bossMissile = new ImageIcon("enemyMissile.png").getImage().getScaledInstance(30, 30, Image.SCALE_SMOOTH);
        heart = new ImageIcon("heart.png").getImage().getScaledInstance(25, 25, Image.SCALE_SMOOTH);
        astronaut = new ImageIcon("astronaut.png").getImage().getScaledInstance(40, 40, Image.SCALE_SMOOTH);

        setupStartScreenUI();
        setupEndScreenUI();
        loadHighScore();
        setupKeyBindings();

        this.setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        Timer mainLoop = new Timer(16, e -> {
            if (!inStartScreen && !isPaused && !isGameOver && !isVictory) {
                updateGame();
            }
            repaint();
        });
        mainLoop.start();
    }

    public boolean isInStartScreen() {
        return inStartScreen;
    }

    public void setPaused(boolean paused) {
        this.isPaused = paused;
    }

    public boolean isPaused() {
        return isPaused;
    }

    private void setupStartScreenUI() {
        int btnW = 160;
        int btnH = 40;
        int centerX = PANEL_WIDTH / 2 - btnW / 2;

        startNewGameBtn.setBounds(centerX, 250, btnW, btnH);
        loadSavedGameBtn.setBounds(centerX, 305, btnW, btnH);
        helpBtn.setBounds(centerX, 360, btnW, btnH);
        startQuitBtn.setBounds(centerX, 415, btnW, btnH);

        Font btnFont = new Font("Arial", Font.BOLD, 14);
        startNewGameBtn.setFont(btnFont);
        loadSavedGameBtn.setFont(btnFont);
        helpBtn.setFont(btnFont);
        startQuitBtn.setFont(btnFont);

        startNewGameBtn.setFocusable(false);
        loadSavedGameBtn.setFocusable(false);
        helpBtn.setFocusable(false);
        startQuitBtn.setFocusable(false);

        startNewGameBtn.addActionListener(e -> startNewGame());
        loadSavedGameBtn.addActionListener(e -> {
            File f = new File(SAVE_FILE);
            if (!f.exists()) {
                JOptionPane.showMessageDialog(this, "No saved game file found!");
                return;
            }
            loadGame(SAVE_FILE);
        });
        helpBtn.addActionListener(e -> showHelpDialog(this));
        startQuitBtn.addActionListener(e -> System.exit(0));

        add(startNewGameBtn);
        add(loadSavedGameBtn);
        add(helpBtn);
        add(startQuitBtn);
    }

    private void setupEndScreenUI() {
        restartBtn.setBounds(PANEL_WIDTH / 2 - 130, PANEL_HEIGHT / 2 + 50, 120, 40);
        restartBtn.setFont(new Font("Arial", Font.BOLD, 14));
        restartBtn.setFocusable(false);
        restartBtn.addActionListener(e -> resetGame());

        endExitBtn.setBounds(PANEL_WIDTH / 2 + 10, PANEL_HEIGHT / 2 + 50, 120, 40);
        endExitBtn.setFont(new Font("Arial", Font.BOLD, 14));
        endExitBtn.setFocusable(false);
        endExitBtn.addActionListener(e -> System.exit(0));

        restartBtn.setVisible(false);
        endExitBtn.setVisible(false);

        add(restartBtn);
        add(endExitBtn);
    }

    public void togglePause() {
        if (!inStartScreen && !isGameOver && !isVictory) {
            this.isPaused = !this.isPaused;
        }
    }

    public void startNewGame() {
        inStartScreen = false;
        hideStartScreenUI();
        resetGame();
    }

    public void resetGame() {
        score = 0;
        life = 3;
        currentUserHealth = userMaxHealth;
        isDead = false;
        isGameOver = false;
        isVictory = false;
        isPaused = false;
        inStartScreen = false;
        isFirstBossWave = true;

        hideStartScreenUI();
        restartBtn.setVisible(false);
        endExitBtn.setVisible(false);

        userX = 370;
        userY = 500;
        enemiesList.clear();
        bossQueue.clear();
        activeBoss = null;
        userMissiles.clear();
        enemyMissiles.clear();
        floatingTexts.clear();
        isBossWave = false;
        
        spawnNormalEnemyWave(3);
    }

    private void hideStartScreenUI() {
        startNewGameBtn.setVisible(false);
        loadSavedGameBtn.setVisible(false);
        helpBtn.setVisible(false);
        startQuitBtn.setVisible(false);
    }

    public void showHelpDialog(Component parent) {
        String instructions = """
            === SPACE SHOOTER GUIDE ===
            
            CONTROLS:
              - Move: Arrow Keys or W, A, S, D
              - Shoot: 'F' Key
              - Pause: 'P' or 'ESC' Key
              - Quick Save: 'F5' Key
            
            GAMEPLAY:
              - Regular Enemies: Destroy to gain +100 Points.
              - Bosses: Fire 25 damage missiles! Defeat each one for +500 Points & +1 LIFE (Max 5).
              - Dynamic Movement: Bosses fly diagonally across the screen!
            
            WIN / LOSE CONDITIONS:
              - Win: Reach a High Score of 10,000 Points!
              - Game Over: Run out of lives.
            """;
        JOptionPane.showMessageDialog(parent, instructions, "How to Play Guide", JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateGame() {
        // Player Movement
        if (!isDead) {
            int speed = 4;
            if (up) userY -= speed;
            if (down) userY += speed;
            if (left) userX -= speed;
            if (right) userX += speed;

            userX = Math.max(0, Math.min(userX, PANEL_WIDTH - 60));
            userY = Math.max(60, Math.min(userY, PANEL_HEIGHT - 60));

            if (fire && canUserFire) {
                canUserFire = false;
                userMissiles.add(new Missile(userX + 20, userY - 15, 10, false));
                Timer cd = new Timer(500, e -> canUserFire = true);
                cd.setRepeats(false);
                cd.start();
            }
        }

        // Enemy Logic
        boolean activeEnemies = false;
        long now = System.currentTimeMillis();

        for (EnemyEntity e : enemiesList) {
            if (e.alive) {
                activeEnemies = true;

                if (now - e.lastDirChange > e.moveInterval) {
                    e.randomizeSpeed();
                    e.lastDirChange = now;
                    e.moveInterval = 1500 + random.nextInt(1500);
                }

                e.x += e.speedX;
                e.y += e.speedY;

                if (e.x <= 0) {
                    e.x = 0;
                    e.speedX = -e.speedX;
                } else if (e.x >= PANEL_WIDTH - 60) {
                    e.x = PANEL_WIDTH - 60;
                    e.speedX = -e.speedX;
                }

                if (e.y <= 50) {
                    e.y = 50;
                    e.speedY = -e.speedY;
                } else if (e.y >= 250) {
                    e.y = 250;
                    e.speedY = -e.speedY;
                }

                if (now - e.lastFireTime > e.fireInterval) {
                    e.lastFireTime = now;
                    e.fireInterval = 1500 + random.nextInt(1500);
                    enemyMissiles.add(new Missile(e.x + 20, e.y + 60, 10, false));
                }
            }
        }

        // Active Boss Vector Movement Logic
        if (activeBoss != null && activeBoss.alive) {
            BossEntity b = activeBoss;
            double dx = b.targetX - b.x;
            double dy = b.targetY - b.y;
            double distance = Math.hypot(dx, dy);

            // Pick a new target if close to current target or movement timer expires
            if (distance < 10 || now - b.lastDirChange > b.moveInterval) {
                b.targetX = random.nextInt(PANEL_WIDTH - 90);
                b.targetY = 70 + random.nextInt(180); // Broader Y movement range
                b.lastDirChange = now;
                b.moveInterval = 2000 + random.nextInt(1500);
            } else {
                // Move towards target along normalized vector at constant speed
                b.x += (dx / distance) * b.speed;
                b.y += (dy / distance) * b.speed;
            }

            // Boss Firing
            if (now - b.lastFireTime > b.fireInterval) {
                b.lastFireTime = now;
                b.fireInterval = 1200 + random.nextInt(1000);
                enemyMissiles.add(new Missile((int) b.x + 30, (int) b.y + 90, 25, true));
            }
        }

        // Sequential Boss Queue Logic
        if (isBossWave && (activeBoss == null || !activeBoss.alive) && !bossQueue.isEmpty() && !isGlitching) {
            triggerGlitchSpawn(() -> {
                activeBoss = bossQueue.remove(0);
                currentBossNumber++;
            });
        }

        // Wave Flow Management
        if (!activeEnemies && (activeBoss == null || !activeBoss.alive) && bossQueue.isEmpty() && !isGlitching) {
            if (!isBossWave) {
                int bossCount;
                if (isFirstBossWave) {
                    bossCount = 2;
                    isFirstBossWave = false;
                } else {
                    bossCount = 1 + random.nextInt(3);
                }
                triggerGlitchSpawn(() -> startBossWaveQueue(bossCount));
            } else {
                int enemyCount = 2 + random.nextInt(4);
                spawnNormalEnemyWave(enemyCount);
            }
        }

        // Move Player Missiles
        Iterator<Missile> uIt = userMissiles.iterator();
        while (uIt.hasNext()) {
            Missile m = uIt.next();
            m.y -= 6;
            if (m.y < -30) {
                uIt.remove();
            }
        }

        // Move Enemy Missiles
        Iterator<Missile> eIt = enemyMissiles.iterator();
        while (eIt.hasNext()) {
            Missile m = eIt.next();
            m.y += 4;
            if (m.y > PANEL_HEIGHT + 30) {
                eIt.remove();
            }
        }

        // Update Floating Text
        Iterator<FloatingText> ftIt = floatingTexts.iterator();
        while (ftIt.hasNext()) {
            FloatingText ft = ftIt.next();
            ft.y -= 1; 
            if (now - ft.spawnTime > 1500) {
                ftIt.remove();
            }
        }

        checkCollisions();
        checkScoreAndWinState();
    }

    private void checkCollisions() {
        if (isDead) return;

        Rectangle playerBounds = new Rectangle(userX, userY, 60, 60);

        // Player Missiles Collisions
        Iterator<Missile> mIterator = userMissiles.iterator();
        while (mIterator.hasNext()) {
            Missile m = mIterator.next();
            Rectangle mBounds = new Rectangle(m.x, m.y, 20, 20);
            boolean missileHit = false;

            for (EnemyEntity e : enemiesList) {
                if (e.alive && mBounds.intersects(new Rectangle(e.x, e.y, 60, 60))) {
                    e.health -= 10;
                    if (e.health <= 0) {
                        e.alive = false;
                        addScore(100);
                    }
                    missileHit = true;
                    break;
                }
            }

            if (!missileHit && activeBoss != null && activeBoss.alive) {
                BossEntity b = activeBoss;
                if (mBounds.intersects(new Rectangle((int) b.x, (int) b.y, 90, 90))) {
                    b.health -= 10;
                    if (b.health <= 0) {
                        b.alive = false;
                        addScore(500);

                        if (life < maxLife) {
                            life++;
                            floatingTexts.add(new FloatingText("+1 LIFE!", (int) b.x + 10, (int) b.y));
                        } else {
                            floatingTexts.add(new FloatingText("MAX LIFE!", (int) b.x + 10, (int) b.y));
                        }
                    }
                    missileHit = true;
                }
            }

            if (missileHit) {
                mIterator.remove();
            }
        }

        // Enemy Missiles Collisions
        if (!isInvulnerable) {
            Iterator<Missile> emIterator = enemyMissiles.iterator();
            while (emIterator.hasNext()) {
                Missile m = emIterator.next();
                int size = m.isBossMissile ? 30 : 20;
                if (new Rectangle(m.x, m.y, size, size).intersects(playerBounds)) {
                    currentUserHealth -= m.damage;
                    emIterator.remove();
                    if (currentUserHealth <= 0) {
                        currentUserHealth = 0;
                        handlePlayerDeath();
                        break;
                    }
                }
            }
        }
    }

    private void handlePlayerDeath() {
        isDead = true;
        up = down = left = right = fire = false;
        life--;

        if (life > 0) {
            Timer respawn = new Timer(2000, e -> {
                userX = 370;
                userY = 500;
                currentUserHealth = userMaxHealth;
                isDead = false;
                triggerInvulnerability();
            });
            respawn.setRepeats(false);
            respawn.start();
        } else {
            isGameOver = true;
            showEndScreenUI();
        }
    }

    private void triggerInvulnerability() {
        isInvulnerable = true;
        Timer flicker = new Timer(100, e -> playerFlickerVisible = !playerFlickerVisible);
        flicker.start();

        Timer duration = new Timer(1500, e -> {
            flicker.stop();
            playerFlickerVisible = true;
            isInvulnerable = false;
        });
        duration.setRepeats(false);
        duration.start();
    }

    private void triggerGlitchSpawn(Runnable onComplete) {
        isGlitching = true;
        Timer gFlicker = new Timer(80, e -> glitchFlickerVisible = random.nextBoolean());
        gFlicker.start();

        Timer delay = new Timer(1200, e -> {
            gFlicker.stop();
            isGlitching = false;
            onComplete.run();
        });
        delay.setRepeats(false);
        delay.start();
    }

    private void spawnNormalEnemyWave(int count) {
        isBossWave = false;
        enemiesList.clear();
        bossQueue.clear();
        activeBoss = null;
        for (int i = 0; i < count; i++) {
            int startX = 60 + i * (PANEL_WIDTH - 180) / Math.max(1, count - 1);
            enemiesList.add(new EnemyEntity(startX, 80, 100));
        }
    }

    private void startBossWaveQueue(int bossCount) {
        isBossWave = true;
        bossQueue.clear();
        activeBoss = null;
        totalBossesInWave = bossCount;
        currentBossNumber = 0;

        for (int i = 0; i < bossCount; i++) {
            bossQueue.add(new BossEntity(PANEL_WIDTH / 2 - 45, 70, 400));
        }

        activeBoss = bossQueue.remove(0);
        currentBossNumber = 1;
    }

    private void addScore(int delta) {
        score += delta;
        if (score > highScore) {
            highScore = score;
            saveHighScore();
        }
    }

    private void checkScoreAndWinState() {
        if (score >= 10000) {
            isVictory = true;
            showEndScreenUI();
        }
    }

    private void showEndScreenUI() {
        restartBtn.setVisible(true);
        endExitBtn.setVisible(true);
    }

    // --- Persistence ---
    private void saveHighScore() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(HIGH_SCORE_FILE))) {
            pw.println(highScore);
        } catch (IOException ignored) {}
    }

    private void loadHighScore() {
        try (BufferedReader br = new BufferedReader(new FileReader(HIGH_SCORE_FILE))) {
            highScore = Integer.parseInt(br.readLine());
        } catch (Exception ignored) {
            highScore = 0;
        }
    }

    public void saveGame(String filename) {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filename))) {
            oos.writeInt(score);
            oos.writeInt(life);
            oos.writeInt(userX);
            oos.writeInt(userY);
            oos.writeInt(currentUserHealth);
            oos.writeBoolean(isBossWave);
            oos.writeBoolean(isFirstBossWave);
            oos.writeObject(enemiesList);
            oos.writeObject(activeBoss);
            oos.writeObject(bossQueue);
            oos.writeInt(totalBossesInWave);
            oos.writeInt(currentBossNumber);
            JOptionPane.showMessageDialog(this, "Game Saved Successfully!");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    public void loadGame(String filename) {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filename))) {
            score = ois.readInt();
            life = ois.readInt();
            userX = ois.readInt();
            userY = ois.readInt();
            currentUserHealth = ois.readInt();
            isBossWave = ois.readBoolean();
            isFirstBossWave = ois.readBoolean();
            
            enemiesList.clear();
            enemiesList.addAll((List<EnemyEntity>) ois.readObject());
            activeBoss = (BossEntity) ois.readObject();
            bossQueue.clear();
            bossQueue.addAll((List<BossEntity>) ois.readObject());
            totalBossesInWave = ois.readInt();
            currentBossNumber = ois.readInt();

            userMissiles.clear();
            enemyMissiles.clear();
            floatingTexts.clear();
            isDead = false;
            isGameOver = false;
            isVictory = false;
            isPaused = false;
            inStartScreen = false;

            hideStartScreenUI();
            restartBtn.setVisible(false);
            endExitBtn.setVisible(false);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Failed to load save file.");
        }
    }

    private void setupKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("pressed UP"), "p_up");
        im.put(KeyStroke.getKeyStroke("pressed DOWN"), "p_dn");
        im.put(KeyStroke.getKeyStroke("pressed LEFT"), "p_lt");
        im.put(KeyStroke.getKeyStroke("pressed RIGHT"), "p_rt");
        im.put(KeyStroke.getKeyStroke("pressed W"), "p_up");
        im.put(KeyStroke.getKeyStroke("pressed S"), "p_dn");
        im.put(KeyStroke.getKeyStroke("pressed A"), "p_lt");
        im.put(KeyStroke.getKeyStroke("pressed D"), "p_rt");
        im.put(KeyStroke.getKeyStroke("pressed F"), "p_f");
        im.put(KeyStroke.getKeyStroke("pressed P"), "p_pause");
        im.put(KeyStroke.getKeyStroke("pressed ESCAPE"), "p_pause");
        im.put(KeyStroke.getKeyStroke("pressed F5"), "p_save");

        am.put("p_up", new KeyFlag("UP", true));
        am.put("p_dn", new KeyFlag("DOWN", true));
        am.put("p_lt", new KeyFlag("LEFT", true));
        am.put("p_rt", new KeyFlag("RIGHT", true));
        am.put("p_f", new KeyFlag("fire", true));
        am.put("p_pause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                togglePause();
            }
        });
        am.put("p_save", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!inStartScreen && !isGameOver && !isVictory) {
                    saveGame(SAVE_FILE);
                }
            }
        });

        im.put(KeyStroke.getKeyStroke("released UP"), "r_up");
        im.put(KeyStroke.getKeyStroke("released DOWN"), "r_dn");
        im.put(KeyStroke.getKeyStroke("released LEFT"), "r_lt");
        im.put(KeyStroke.getKeyStroke("released RIGHT"), "r_rt");
        im.put(KeyStroke.getKeyStroke("released W"), "r_up");
        im.put(KeyStroke.getKeyStroke("released S"), "r_dn");
        im.put(KeyStroke.getKeyStroke("released A"), "r_lt");
        im.put(KeyStroke.getKeyStroke("released D"), "r_rt");
        im.put(KeyStroke.getKeyStroke("released F"), "r_f");

        am.put("r_up", new KeyFlag("UP", false));
        am.put("r_dn", new KeyFlag("DOWN", false));
        am.put("r_lt", new KeyFlag("LEFT", false));
        am.put("r_rt", new KeyFlag("RIGHT", false));
        am.put("r_f", new KeyFlag("fire", false));
    }

    private class KeyFlag extends AbstractAction {
        private final String key;
        private final boolean state;

        KeyFlag(String key, boolean state) {
            this.key = key;
            this.state = state;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            if (inStartScreen) return;
            switch (key) {
                case "UP" -> up = state;
                case "DOWN" -> down = state;
                case "LEFT" -> left = state;
                case "RIGHT" -> right = state;
                case "fire" -> fire = state;
            }
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        super.paintComponent(g);

        g2d.drawImage(background, 0, 0, this);

        if (inStartScreen) {
            g2d.setColor(new Color(0, 0, 0, 200));
            g2d.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

            g2d.setColor(Color.CYAN);
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.drawString("SPACE SHOOTER", PANEL_WIDTH / 2 - 210, 150);

            g2d.setColor(Color.YELLOW);
            g2d.setFont(new Font("Arial", Font.BOLD, 18));
            g2d.drawString("HIGH SCORE: " + highScore, PANEL_WIDTH / 2 - 80, 200);
            return;
        }

        // Top HUD Area - Hearts
        g2d.drawImage(astronaut, 15, 10, this);
        for (int i = 0; i < life; i++) {
            g2d.drawImage(heart, 65 + i * 28, 17, this);
        }

        g2d.setColor(Color.YELLOW);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.drawString("SCORE: " + score, 480, 28);
        g2d.drawString("HIGH SCORE: " + highScore, 620, 28);

        // Draw Missiles
        for (Missile m : userMissiles) {
            g2d.drawImage(userMissile, m.x, m.y, this);
        }
        for (Missile m : enemyMissiles) {
            g2d.drawImage(m.isBossMissile ? bossMissile : enemyMissile, m.x, m.y, this);
        }

        // Draw Player
        if (!isDead && playerFlickerVisible) {
            g2d.drawImage(user, userX, userY, this);
            displayHealth(g2d, userX, userY, 60, 6, currentUserHealth, userMaxHealth, null);
        }

        // Draw Enemies
        for (EnemyEntity e : enemiesList) {
            if (e.alive) {
                g2d.drawImage(enemy, e.x, e.y, this);
                displayHealth(g2d, e.x, e.y, 60, 6, e.health, e.maxHealth, null);
            }
        }

        // Draw Boss
        if (isGlitching && glitchFlickerVisible) {
            g2d.drawImage(boss, 355, 70, this);
        } else if (activeBoss != null && activeBoss.alive) {
            BossEntity b = activeBoss;
            g2d.drawImage(boss, (int) b.x, (int) b.y, this);
            String bossLabel = "BOSS (" + currentBossNumber + "/" + totalBossesInWave + ")";
            displayHealth(g2d, (int) b.x, (int) b.y, 90, 8, b.health, b.maxHealth, bossLabel);
        }

        // Floating Reward Text
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        g2d.setColor(Color.GREEN);
        for (FloatingText ft : floatingTexts) {
            g2d.drawString(ft.text, ft.x, ft.y);
        }

        // Pause Overlay
        if (isPaused && !isGameOver && !isVictory) {
            g2d.setColor(new Color(0, 0, 0, 150));
            g2d.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.drawString("PAUSED", PANEL_WIDTH / 2 - 100, PANEL_HEIGHT / 2);
            g2d.setFont(new Font("Arial", Font.PLAIN, 18));
            g2d.drawString("Press 'P' or 'ESC' to Resume", PANEL_WIDTH / 2 - 115, PANEL_HEIGHT / 2 + 40);
        }

        
        if (isGameOver) {
            g2d.setColor(new Color(0, 0, 0, 180));
            g2d.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g2d.setColor(Color.RED);
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.drawString("GAME OVER", PANEL_WIDTH / 2 - 140, PANEL_HEIGHT / 2 - 20);
        }

        if (isVictory) {
            g2d.setColor(new Color(0, 0, 0, 180));
            g2d.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
            g2d.setColor(Color.GREEN);
            g2d.setFont(new Font("Arial", Font.BOLD, 48));
            g2d.drawString("VICTORY!", PANEL_WIDTH / 2 - 110, PANEL_HEIGHT / 2 - 40);
            g2d.setFont(new Font("Arial", Font.BOLD, 22));
            g2d.drawString("Target Score of 10,000 Achieved!", PANEL_WIDTH / 2 - 170, PANEL_HEIGHT / 2);
        }
    }

    private void displayHealth(Graphics2D g2d, int x, int y, int barWidth, int barHeight, int currentHP, int maxHP, String label) {
        float percent = Math.max(0, Math.min(1.0f, (float) currentHP / maxHP));
        int currentBarWidth = (int) (percent * barWidth);
        int barY = y - barHeight - 4;

        if (label != null) {
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.CYAN);
            g2d.drawString(label, x, barY - 3);
        }

        g2d.setColor(new Color(80, 0, 0));
        g2d.fillRect(x, barY, barWidth, barHeight);

        g2d.setColor(new Color(220, 20, 60));
        g2d.fillRect(x, barY, currentBarWidth, barHeight);

        g2d.setColor(Color.WHITE);
        g2d.drawRect(x, barY, barWidth, barHeight);
    }

}