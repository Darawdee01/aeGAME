import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;


public class aeGAME extends JPanel {
    static final int W = 900, H = 400;
    Map<Integer, Boolean> keys = new HashMap<>();

    Player p1, p2;

    List<Effect> effects = new ArrayList<>();

    Timer timer;

    Image logo;
    Image menuBg;

    // NEW
    static Map<Stage, Image> stageBgs = new HashMap<>(); 
    Stage selectedStage = null; 

    static Image[] hitImgs = new Image[4]; // โจมตีปกติ
    static Image[][] skillImgs = new Image[4][3]; // skill 0,1,2

    static {
        try {
            // โหลดภาพเอฟเฟค
            hitImgs[0] = new ImageIcon("imgskill/karina_hit.png").getImage();
            hitImgs[1] = new ImageIcon("imgskill/gisell_hit.png").getImage();
            hitImgs[2] = new ImageIcon("imgskill/winter_hit.png").getImage();
            hitImgs[3] = new ImageIcon("imgskill/ningning_hit.png").getImage();

            skillImgs[0][0] = new ImageIcon("imgskill/karina_skill0.png").getImage();
            skillImgs[0][1] = new ImageIcon("imgskill/karina_skill1.png").getImage();
            skillImgs[0][2] = new ImageIcon("imgskill/karina_skill2.png").getImage();

            skillImgs[1][0] = new ImageIcon("imgskill/gisell_skill0.png").getImage();
            skillImgs[1][1] = new ImageIcon("imgskill/gisell_skill1.png").getImage();
            skillImgs[1][2] = new ImageIcon("imgskill/gisell_skill2.png").getImage();

            skillImgs[2][0] = new ImageIcon("imgskill/winter_skill0.png").getImage();
            skillImgs[2][1] = new ImageIcon("imgskill/winter_skill1.png").getImage();
            skillImgs[2][2] = new ImageIcon("imgskill/winter_skill2.png").getImage();

            skillImgs[3][0] = new ImageIcon("imgskill/ningning_skill0.png").getImage();
            skillImgs[3][1] = new ImageIcon("imgskill/ningning_skill1.png").getImage();
            skillImgs[3][2] = new ImageIcon("imgskill/ningning_skill2.png").getImage();
            
            // โหลดภาพพื้นหลังด่าน
            stageBgs.put(Stage.SAVAGE, new ImageIcon("images/savage.png").getImage());
            stageBgs.put(Stage.SUPERNOVA, new ImageIcon("images/supernova.png").getImage());
            stageBgs.put(Stage.ARMAGEDDON, new ImageIcon("images/armageddon.png").getImage());

        } catch (Exception e) {
            System.out.println("โหลดภาพเอฟเฟค/พื้นหลังไม่สำเร็จ: " + e);
        }
    }

    enum State {
        MENU, SELECT_CHAR, STAGE_SELECT, PLAY, OVER 
    }

    enum Stage {
        SAVAGE("savage (normal)", 1.0, 1.0, 1.0, "savage.png"),
        SUPERNOVA("supernova (Easy: CD/DMG-)", 1.2, 0.6, 0.5, "supernova.png"),
        ARMAGEDDON("armageddon (Hard: CD/DMG+)", 0.8, 1.4, 1.5, "armageddon.png"); 

        final String name;
        final double hpMult; 
        final double cdMult; 
        final double dmgMult; 
        final String backgroundFile;

        Stage(String name, double hpMult, double cdMult, double dmgMult, String backgroundFile) {
            this.name = name;
            this.hpMult = hpMult;
            this.cdMult = cdMult;
            this.dmgMult = dmgMult;
            this.backgroundFile = backgroundFile;
        }
    }

    State state = State.MENU;
    int selected1 = 0, selected2 = 1;
    int selectedStageIndex = 0; 
    JButton startButton, exitButton;
    // START: เพิ่มปุ่มกลับหน้าหลัก
    JButton backButton;
    // END: เพิ่มปุ่มกลับหน้าหลัก

    public aeGAME() {

        setPreferredSize(new Dimension(W, H));
        setBackground(Color.DARK_GRAY);
        setFocusable(true);
        
        requestFocusInWindow();

        try {
            logo = new ImageIcon("images/logo1.png").getImage();
            menuBg = new ImageIcon("images/menubg.png").getImage();
        } catch (Exception e) {
            System.out.println("โหลดภาพไม่สำเร็จ: " + e);
        }

        setLayout(null);

        startButton = createMenuButton("START", 380, 250, e -> {
            remove(startButton);
            remove(exitButton);
            state = State.SELECT_CHAR; 
            revalidate();
            repaint();
            requestFocusInWindow(); 
        });

        exitButton = createMenuButton("EXIT", 380, 320, e -> System.exit(0));
        
        // START: สร้างปุ่มกลับหน้าหลัก
        backButton = createMenuButton("BACK TO MENU", 380, H / 2 + 50, e -> goToMenu());
        backButton.setVisible(false);
        backButton.setBounds(380 - 30, H / 2 + 50, 200, 60); 

backButton.setVisible(false);
        add(backButton);
        
        
        add(startButton);
        add(exitButton);

        addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                keys.put(e.getKeyCode(), true);
                if (state == State.SELECT_CHAR) {
                    handleCharacterSelectKeys(e.getKeyCode());
                } else if (state == State.STAGE_SELECT) {
                    handleStageSelectKeys(e.getKeyCode());
                }
            }

            public void keyReleased(KeyEvent e) {
                keys.put(e.getKeyCode(), false);
            }
        });

        timer = new Timer(16, e -> gameLoop());
        timer.start();
    }
    
    // START: Method สำหรับกลับหน้า Menu
    void goToMenu() {
        state = State.MENU;
        remove(backButton);
        backButton.setVisible(false); // ซ่อนปุ่มเมื่อกลับหน้าเมนู
        
        // เพิ่มปุ่ม START/EXIT กลับเข้ามา
        add(startButton);
        add(exitButton);
        startButton.setVisible(true);
        exitButton.setVisible(true);

        revalidate();
        repaint();
        requestFocusInWindow();
    }
    // END: Method สำหรับกลับหน้า Menu

    JButton createMenuButton(String text, int x, int y, ActionListener action) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                // ... (โค้ดเดิม)
                super.paintComponent(g);
                if (getModel().isRollover())
                    g.setColor(Color.ORANGE);
                else
                    g.setColor(Color.YELLOW);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g.setColor(Color.BLACK);
                g.setFont(new Font("Comic Sans MS", Font.PLAIN, 24));
                FontMetrics fm = g.getFontMetrics();
                int stringWidth = fm.stringWidth(getText());
                int stringHeight = fm.getAscent();
                g.drawString(getText(), (getWidth() - stringWidth) / 2, (getHeight() + stringHeight) / 2 - 4);
                // ... (โค้ดเดิม)
            }
        };
        btn.setBounds(x, y, 140, 50);
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.addActionListener(action);
        return btn;
    }

    void handleCharacterSelectKeys(int code) {
        if (code == KeyEvent.VK_A)
            selected1 = (selected1 + Player.templates.length - 1) % Player.templates.length;
        if (code == KeyEvent.VK_D)
            selected1 = (selected1 + 1) % Player.templates.length;
            
        if (code == KeyEvent.VK_J)
            selected2 = (selected2 + Player.templates.length - 1) % Player.templates.length;
        if (code == KeyEvent.VK_L)
            selected2 = (selected2 + 1) % Player.templates.length;

        if (code == KeyEvent.VK_ENTER) {
            state = State.STAGE_SELECT; 
        }
    }
    

    void handleStageSelectKeys(int code) {
        if (code == KeyEvent.VK_W)
            selectedStageIndex = (selectedStageIndex + Stage.values().length - 1) % Stage.values().length;
        if (code == KeyEvent.VK_S)
            selectedStageIndex = (selectedStageIndex + 1) % Stage.values().length;

        if (code == KeyEvent.VK_ENTER) {
            Stage stageToStart = Stage.values()[selectedStageIndex];
            selectedStage = stageToStart; // เก็บด่านที่เลือก
            
            p1 = Player.fromTemplate(selected1, 100, H - 120, true, stageToStart);
            p2 = Player.fromTemplate(selected2, W - 160, H - 120, false, stageToStart);
            p1.facingRight = true;
            p2.facingRight = false;
            state = State.PLAY;
        }
    }

    void gameLoop() {
        if (state == State.PLAY && p1 != null && p2 != null) {
            processInput();
            updateGame();
            p1.updateCooldown();
            p2.updateCooldown();
            checkEnd();
        }
        repaint();
    }

    void processInput() {
        if (isKeyDown(KeyEvent.VK_A))
            p1.moveLeft();
        if (isKeyDown(KeyEvent.VK_D))
            p1.moveRight();
        if (isKeyDown(KeyEvent.VK_J))
            p2.moveLeft();
        if (isKeyDown(KeyEvent.VK_L))
            p2.moveRight();

        if (isKeyDown(KeyEvent.VK_S) && state == State.PLAY) 
            p1.attack(p2, effects);
        if (isKeyDown(KeyEvent.VK_K))
            p2.attack(p1, effects);

        if (isKeyDown(KeyEvent.VK_Q))
            p1.skill(p2, 0, effects);
        if (isKeyDown(KeyEvent.VK_W) && state == State.PLAY) 
            p1.skill(p2, 1, effects);
        if (isKeyDown(KeyEvent.VK_E))
            p1.skill(p2, 2, effects);

        if (isKeyDown(KeyEvent.VK_U))
            p2.skill(p1, 0, effects);
        if (isKeyDown(KeyEvent.VK_I))
            p2.skill(p1, 1, effects);
        if (isKeyDown(KeyEvent.VK_O))
            p2.skill(p1, 2, effects);
    }

    boolean isKeyDown(int code) {
        return keys.getOrDefault(code, false);
    }

    void updateGame() {
        // การพลิกตัวละครตามตำแหน่ง
        if (p1.x < p2.x) p1.facingRight = false; 
        if (p1.x > p2.x) p1.facingRight = true; 
        if (p2.x < p1.x) p2.facingRight = false; 
        if (p2.x > p1.x) p2.facingRight = true; 

        p1.clamp(0, W);
        p2.clamp(0, W);

        Iterator<Effect> it = effects.iterator();
        while (it.hasNext()) {
            if (it.next().update())
                it.remove();
        }
    }

    void checkEnd() {
        
        if (p1.isDead() || p2.isDead()) {
            state = State.OVER;
            // START: แสดงปุ่มกลับหน้าหลักเมื่อจบเกม
            backButton.setVisible(true);
            // END: แสดงปุ่มกลับหน้าหลักเมื่อจบเกม
        }
    }

    static class Effect {
        int x, y, w, h;
        Image sprite;
        int duration;

        public Effect(int x, int y, int w, int h, Image sprite, int duration) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            
            this.sprite = sprite;
            this.duration = duration;
        }

        public boolean update() {
            duration--;
            return duration <= 0; 
        }

        public void draw(Graphics g) {
            if (sprite != null)
                g.drawImage(sprite, x, y, w, h, null);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (state == State.MENU) {
            paintMenu(g);
            return;
        }
        if (state == State.SELECT_CHAR) {
            paintCharacterSelect(g);
            return;
        }
        if (state == State.STAGE_SELECT) {
            paintStageSelect(g);
            return;
        }
        paintPlay(g);
        if (state == State.OVER) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, W, H);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Comic Sans MS", Font.PLAIN, 24));
            String win = p1.isDead() ? "Player 2 win!" : "Player 1 win!";
            int stringWidth = g.getFontMetrics().stringWidth(win);
            g.drawString(win, W / 2 - stringWidth / 2, H / 2 - 20); 

        }
    }
    
    void paintMenu(Graphics g) {
        g.drawImage(menuBg, 0, 0, W, H, null);
        g.drawImage(logo, W / 2 - 150, 50, 300, 100, null);
    }

    // วาดหน้าเลือกตัวละคร
    void paintCharacterSelect(Graphics g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Comic Sans MS", Font.PLAIN, 24));
        
        g.drawString("select charlecter (P1: A/D, P2: J/L)", 30, 50);
        g.setColor(Color.YELLOW);
        g.drawString("press Enter for select stage", W / 2 - g.getFontMetrics().stringWidth("press Enter for select stage") / 2, 360);
        
        int baseX = 70;
        for (int i = 0; i < Player.templates.length; i++) {
            int x = baseX + i * 200;
            Player t = Player.templates[i];
            
            // Highlight P1
            if (i == selected1) {
                g.setColor(Color.CYAN);
                g.fillRect(x - 5, 95, 150, 170);
            }
            // Highlight P2 (กรอบซ้อน)   
            if (i == selected2) {
                g.setColor(Color.MAGENTA);
                g.drawRect(x - 8, 92, 156, 176);
                g.drawRect(x - 7, 93, 154, 174);
            }

            g.setColor(Color.DARK_GRAY);
            g.fillRect(x, 100, 140, 160);
            g.setColor(Color.WHITE);
            g.drawRect(x, 100, 140, 160);
            
            g.drawString(t.name, x + 40, 130);
            try {
                Image img = new ImageIcon("images/" + t.name.toLowerCase() + ".png").getImage();
                g.drawImage(img, x + 20, 140, 100, 100, null);
            } catch (Exception ignored) {
            }
        }
    }
    
    // วาดหน้าเลือกด่าน
    void paintStageSelect(Graphics g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Comic Sans MS", Font.PLAIN, 24));
        g.drawString("select stage (W/S)", W / 2 - g.getFontMetrics().stringWidth("select stage (W/S)") / 2, 80);

        Stage[] stages = Stage.values();
        int baseY = 150;
        int gap = 80;

        for (int i = 0; i < stages.length; i++) {
            Stage s = stages[i];
            
            if (i == selectedStageIndex) {
                g.setColor(Color.YELLOW);
                g.fillRect(W / 2 - 300, baseY + i * gap - 5, 600, 50);
                g.setColor(Color.BLACK);
            } else {
                g.setColor(Color.LIGHT_GRAY);
            }
            
            g.setFont(new Font("Comic Sans MS", Font.PLAIN, 24));
            g.drawString(s.name, W / 2 - g.getFontMetrics().stringWidth(s.name) / 2, baseY + i * gap + 30);
        }

        g.setColor(Color.CYAN);
        g.setFont(g.getFont().deriveFont(24f));
        g.drawString("press Enter for start", W / 2 - g.getFontMetrics().stringWidth("press Enter for start") / 2, baseY + stages.length * gap + 50);
    }

    void paintPlay(Graphics g) {
        // วาดภาพพื้นหลังด่านที่เลือก
        if (selectedStage != null) {
            Image bg = stageBgs.get(selectedStage);
            if (bg != null) {
                g.drawImage(bg, 0, 0, W, H, null);
            } else {
                // ถ้าโหลดภาพไม่ได้ ให้ใช้พื้นหลังสีเทาเดิม
                g.setColor(new Color(50, 50, 50)); 
                g.fillRect(0, 0, W, H);
            }
        } else {
            g.setColor(new Color(50, 50, 50)); 
            g.fillRect(0, 0, W, H);
        }
        
        // พื้นที่ยืน
        g.setColor(new Color(100, 100, 100)); 
        g.fillRect(0, H - 80, W, 80);

        p1.draw(g);
        p2.draw(g);
        for (Effect e : effects)
            e.draw(g);
        drawHUD(g, p1, 10, 10, "Player 1 (A/D/S/Q/W/E)");
        drawHUD(g, p2, W - 220, 10, "Player 2 (J/L/K/U/I/O)");
    }

    void drawHUD(Graphics g, Player p, int x, int y, String title) {
        g.setColor(Color.WHITE);
        g.setFont(new Font("Comic Sans MS", Font.PLAIN, 16));
        g.drawString(title, x, y + 10);
        
        // Health Bar
        g.setColor(Color.GRAY);
        g.fillRect(x, y + 20, 200, 15);
        g.setColor(Color.RED);
        int hpw = (int) (200 * (p.hp / (double) p.hpMax));
        g.fillRect(x, y + 20, hpw, 15);
        g.setColor(Color.WHITE);
        g.drawRect(x, y + 20, 200, 15);
        
        g.setFont(new Font("Comic Sans MS", Font.PLAIN, 16));
        g.drawString(p.name, x + 70, y + 50);
        p.drawSkills(g, x, y + 60);
    }

    static class Player {
        int x, y, w = 60, h = 80;
        int hpMax = 100, hp = 100, normalDamage = 5; 
        boolean facingRight; 
        boolean isPlayer1;
        Image sprite;
        int speed = 4;
        String name = "Unknown";
        int templateIndex;
        Image hitImg; 
        Image[] skillImgs;
        int[] skillDamage;
        int[] skillCooldownMax;
        int[] skillCooldown; 
        int attackCooldown = 0; 

        static Player[] templates = {
                template("Karina"), template("Gisell"), template("Winter"), template("Ningning")
        };

        public Player(int x, int y, boolean isP1) {
            this.x = x;
            this.y = y;
            this.isPlayer1 = isP1;
        }

        static Player template(String name) {
            Player p = new Player(0, 0, true);
            p.name = name;
            return p;
        }

        static Player fromTemplate(int i, int x, int y, boolean isP1, aeGAME.Stage stage) {
            Player t = templates[i];
            Player p = new Player(x, y, isP1);
            p.name = t.name;
            p.templateIndex = i;

            try {
                p.sprite = new ImageIcon("images/" + t.name.toLowerCase() + ".png").getImage();
                p.hitImg = aeGAME.hitImgs[i]; 

                int baseHp = 100;
                int baseDmg = 5;
                int[] baseSkillDmg = { 20, 25, 35 };
                int[] baseSkillCdMax = { 120, 180, 240 };
                
                // กำหนด BASE STATS ของแต่ละตัวละคร
                switch (i) {
                    case 0: // Karina 
                        baseHp = 100;
                        baseDmg = 2;
                        baseSkillDmg = new int[] { 20, 30, 35 }; 
                        baseSkillCdMax = new int[] { 60, 120, 240 }; 
                        break;
                    case 1: // Gisell 
                        baseHp = 120;
                        baseDmg = 2;
                        baseSkillDmg = new int[] { 15, 20, 25 };
                        baseSkillCdMax = new int[] { 80, 120, 160 }; 
                        break;
                    case 2: // Winter 
                        baseHp = 90;
                        baseDmg = 2;
                        baseSkillDmg = new int[] { 30, 40, 50 };
                        baseSkillCdMax = new int[] { 180, 300, 360 }; 
                        break;
                    case 3: // Ningning 
                        baseHp = 150;
                        baseDmg = 2;
                        baseSkillDmg = new int[] { 10, 15, 20 };
                        baseSkillCdMax = new int[] { 60, 80, 120 }; 
                        break;
                }
                
                // ใช้ Stage Modifiers คำนวณค่าสุดท้าย

                p.hpMax = p.hp = (int) (baseHp * stage.hpMult);
                p.normalDamage = (int) (baseDmg * stage.dmgMult);
                
                // คำนวณความเสียหายสกิลจาก baseSkillDmg และ stage.dmgMult
                p.skillDamage = new int[baseSkillDmg.length];
                for (int j = 0; j < baseSkillDmg.length; j++) {
                    p.skillDamage[j] = (int) (baseSkillDmg[j] * stage.dmgMult);
                }
                
                // คำนวณ Cooldown จาก baseSkillCdMax และ stage.cdMult
                p.skillCooldownMax = new int[baseSkillCdMax.length];
                for (int j = 0; j < baseSkillCdMax.length; j++) {

                    p.skillCooldownMax[j] = (int) (baseSkillCdMax[j] * stage.cdMult);

                    if (p.skillCooldownMax[j] < 30) p.skillCooldownMax[j] = 30; 
                }

                p.skillImgs = aeGAME.skillImgs[i];

            } catch (Exception e) {
                System.out.println("⚠️ โหลดภาพไม่สำเร็จ: " + t.name + " (" + e.getMessage() + ")");
            }

            if (p.skillCooldownMax != null) {
                p.skillCooldown = new int[p.skillCooldownMax.length];
            } else {
                p.skillCooldown = new int[3];
                p.skillCooldownMax = new int[] { 100, 100, 100 };
            }
            
            return p;
        }
        
        void moveLeft() {
            x -= speed;
        }

        void moveRight() {
            x += speed;
        }

        boolean isDead() {
            return hp <= 0;
        }

        void clamp(int minX, int maxX) {
            if (x < minX)
                x = minX;
            if (x + w > maxX)
                x = maxX - w;
        }

        void attack(Player target, List<Effect> effects) {

            if (attackCooldown > 0) return; 
            
            if (Math.abs(x - target.x) < 100) { 

                target.hp = Math.max(0, target.hp - normalDamage);

                effects.add(new Effect(target.x, target.y, 80, 80, hitImg, 10));

                attackCooldown = 15; 
            }
        }

        void skill(Player target, int idx, List<Effect> effects) {

            if (skillCooldown[idx] > 0) 
            return;

            if (Math.abs(x - target.x) < 200) {
                target.hp = Math.max(0, target.hp - skillDamage[idx]);
                effects.add(new Effect(target.x, target.y, 80, 80, skillImgs[idx], 15));

                skillCooldown[idx] = skillCooldownMax[idx];
            }
        }

        void draw(Graphics g) {
            if (sprite != null) {
                int drawX = facingRight ? x : x + w;
                int drawW = facingRight ? w : -w;
                g.drawImage(sprite, drawX, y, drawW, h, null);
            } else {
                g.setColor(isPlayer1 ? Color.CYAN : Color.PINK);
                g.fillRect(x, y, w, h);
            }
        }

        void updateCooldown() {
            for (int i = 0; i < skillCooldown.length; i++) {
                if (skillCooldown[i] > 0)
                    skillCooldown[i]--;
            }
            if (attackCooldown > 0) attackCooldown--;
        }

        void drawSkills(Graphics g, int baseX, int baseY) {
            int size = 60;
            int gap = 20;
            String[] keys = isPlayer1 ? new String[]{"Q", "W", "E"} : new String[]{"U", "I", "O"};

            for (int i = 0; i < skillCooldown.length; i++) {
                int sx = baseX + i * (size + gap);

                // 1. วาดภาพสกิล
                if (skillImgs != null && i < skillImgs.length && skillImgs[i] != null) {
                    g.drawImage(skillImgs[i], sx, baseY, size, size, null);
                } else {
                    g.setColor(new Color(100, 100, 100));
                    g.fillRect(sx, baseY, size, size);
                }

                // 2. ถ้าสกิลยังติดคูลดาวน์
                if (skillCooldown[i] > 0) {
                    // โอเวอร์เลย์สีดำโปร่งแสง
                    g.setColor(new Color(0, 0, 0, 180));
                    g.fillRect(sx, baseY, size, size);

                    // วาดตัวเลขคูลดาวน์
                    int cooldownFrames = skillCooldown[i];
                    int cooldownSeconds = (int) Math.ceil(cooldownFrames / 60.0); 

                    g.setColor(Color.RED);
                    g.setFont(new Font("Comic Sans MS", Font.PLAIN, 16));
                    String time = String.valueOf(cooldownSeconds);
                    FontMetrics fm = g.getFontMetrics();
                    int x_offset = (size - fm.stringWidth(time)) / 2;
                    int y_offset = (size + fm.getAscent()) / 2 - 4;
                    g.drawString(time, sx + x_offset, baseY + y_offset);
                }

                // 3. วาดกรอบและ Key Hint
                g.setColor(Color.WHITE);
                g.drawRect(sx, baseY, size, size);
                g.setColor(Color.YELLOW);
                g.setFont(new Font("Comic Sans MS", Font.PLAIN, 14));
                g.drawString(keys[i], sx + size - 15, baseY + size + 15);
            }
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Javafight Demo");
            aeGAME panel = new aeGAME();
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.getContentPane().add(panel);
            f.pack();
            f.setResizable(false);
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}