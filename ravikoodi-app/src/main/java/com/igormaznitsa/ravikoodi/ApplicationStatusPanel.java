package com.igormaznitsa.ravikoodi;

import com.igormaznitsa.ravikoodi.kodijsonapi.ApplicationProperties;
import com.igormaznitsa.ravikoodi.kodijsonapi.ExecuteAction;
import com.igormaznitsa.ravikoodi.kodijsonapi.KodiService;
import java.awt.Component;
import java.awt.event.KeyEvent;
import java.util.Hashtable;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.basic.BasicSliderUI;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ApplicationStatusPanel extends javax.swing.JPanel {

  private static final Logger LOGGER = LoggerFactory.getLogger(ApplicationStatusPanel.class);

  private final ScheduledExecutorService scheduledExecutor;
  private final ApplicationPreferences preferences;

  private final Icon APP_ICON_NOTCONNECTED = new ImageIcon(Utils.loadImage("64_app_icon_red.png"));
  private final Icon APP_ICON_CONNECTED = new ImageIcon(Utils.loadImage("64_app_icon_green.png"));
  private final AtomicLong updateStatusCounter = new AtomicLong();
  private final MainFrame parent;
  private volatile boolean allowListenersProcessing = true;
  private volatile boolean ignoreRefresh = false;
  private javax.swing.JButton buttonBack;
  private javax.swing.JButton buttonChangeRatio;
  private javax.swing.JButton buttonDown;
  private javax.swing.JButton buttonHome;
  private javax.swing.JButton buttonLeft;
  private javax.swing.JToggleButton buttonMute;
  private javax.swing.JButton buttonReboot;
  private javax.swing.JButton buttonRight;
  private javax.swing.JButton buttonSelect;
  private javax.swing.JButton buttonSendText;
  private javax.swing.JButton buttonShowContextMenu;
  private javax.swing.JButton buttonShutdown;
  private javax.swing.JButton buttonUp;
  private javax.swing.JButton buttonZoomIn;
  private javax.swing.JButton buttonZoomOut;
  private javax.swing.Box.Filler filler1;
  private javax.swing.Box.Filler filler2;
  private javax.swing.JPanel jPanel1;
  private javax.swing.JLabel labelApplicationName;
  private javax.swing.JPanel panelCommonControlButtons;
  private javax.swing.JPanel panelControlButtons;
  private javax.swing.JSlider sliderVolume;

  public ApplicationStatusPanel(
      @NonNull final MainFrame parent,
      @NonNull final ScheduledExecutorService executors,
      @NonNull final ApplicationPreferences preferences) {
    this.parent = parent;
    this.scheduledExecutor = executors;
    this.preferences = preferences;

    initComponents();
    final Hashtable<Integer, JLabel> labels = new Hashtable<>();

    labels.put(0, new JLabel("0%"));
    labels.put(25, new JLabel("25%"));
    labels.put(50, new JLabel("50%"));
    labels.put(75, new JLabel("75%"));
    labels.put(100, new JLabel("100%"));

    this.sliderVolume.setLabelTable(labels);

    setEnableComponents(false);

    this.scheduledExecutor.scheduleWithFixedDelay(this::refresh, 1L, 3L, TimeUnit.SECONDS);

    final ApplicationStatusPanel thePanel = this;

    final ChangeListener sliderListener = event -> {
      if (!thePanel.allowListenersProcessing || thePanel.sliderVolume.getValueIsAdjusting()) {
        return;
      }
      final int volume = thePanel.sliderVolume.getValue();
      thePanel.ignoreRefresh = true;
      thePanel.updateStatusCounter.incrementAndGet();
      LOGGER.info("Change application volume: {}%", volume);
      thePanel.runOnKodi("change volume", service -> {
        final long agreedValue = service.setApplicationVolume(volume);
        LOGGER.info("Player agreed volume {}%", agreedValue);
        SwingUtilities.invokeLater(() -> thePanel.showAgreedVolume(agreedValue));
      }, () -> SwingUtilities.invokeLater(() -> thePanel.ignoreRefresh = false));
    };

    this.sliderVolume.addChangeListener(sliderListener);

    this.buttonMute.addActionListener(event -> {
      if (this.allowListenersProcessing) {
        final boolean muted = this.buttonMute.isSelected();
        this.runOnKodi("mute", service -> service.setApplicationMute(muted));
      }
    });

    this.buttonReboot.addActionListener(event -> {
      if (JOptionPane.showConfirmDialog(this.parent, "Do you really want reboot?", "Reboot",
          JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
        this.runOnKodi("reboot", service -> {
          if (!service.rebootSystemIfPermitted()) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this.parent,
                "Kodi has not granted system power control to this connection. "
                    + "Check the Kodi profile permissions.",
                "Reboot unavailable",
                JOptionPane.WARNING_MESSAGE));
          }
        }, () -> SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
            this.parent,
            "Could not verify the reboot permission or confirm the reboot request. "
                + "Check Kodi before trying again.",
            "Reboot",
            JOptionPane.ERROR_MESSAGE)));
      }
    });

    this.buttonShutdown.addActionListener(event -> {
      if (JOptionPane.showConfirmDialog(this.parent, "Do you really want shutdown?", "Shutdown",
          JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
        this.runOnKodi("shutdown", service -> {
          if (!service.shutdownSystemIfPermitted()) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                this.parent,
                "Kodi has not granted system power control to this connection. "
                    + "Check the Kodi profile permissions.",
                "Shutdown unavailable",
                JOptionPane.WARNING_MESSAGE));
          }
        }, () -> SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
            this.parent,
            "Could not verify the shutdown permission or confirm the shutdown request. "
                + "Check Kodi before trying again.",
            "Shutdown",
            JOptionPane.ERROR_MESSAGE)));
      }
    });

    this.initShortcuts();
  }

  private void initShortcuts() {
    this.registerKeyboardAction(e -> this.buttonLeft.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    this.registerKeyboardAction(e -> this.buttonRight.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    this.registerKeyboardAction(e -> this.buttonUp.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_UP, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    this.registerKeyboardAction(e -> this.buttonDown.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    this.registerKeyboardAction(e -> this.buttonBack.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
    this.registerKeyboardAction(e -> this.buttonSelect.doClick(),
        KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, KeyEvent.ALT_DOWN_MASK),
        JComponent.WHEN_IN_FOCUSED_WINDOW);
  }

  private KodiAddress makeKodiAddress() {
    return new KodiAddress(
        this.preferences.getKodiAddress(),
        this.preferences.getKodiPort(),
        this.preferences.getKodiName(),
        this.preferences.getKodiPassword(),
        this.preferences.isKodiSsl()
    );
  }

  public void refresh() {
    if (this.ignoreRefresh) {
      return;
    }
    final long counterValue = this.updateStatusCounter.get();

    final KodiAddress kodiAddress = makeKodiAddress();

    this.scheduledExecutor.submit(() -> {
      if (this.updateStatusCounter.get() == counterValue) {
        final KodiService kodiService;
        try {
          kodiService = new KodiService(kodiAddress, this.preferences.getJsonRequestTimeout());
        } catch (Exception ex) {
          SwingUtilities.invokeLater(() -> SwingUtilities.invokeLater(() -> {
            labelApplicationName.setText("Wrong address");
            ApplicationStatusPanel.this.setEnabled(false);
          }));
          return;
        }

        try {
          final ApplicationProperties properties = kodiService.getAllApplicationProperties();
          SwingUtilities.invokeLater(() -> {
            if (this.updateStatusCounter.getAndIncrement() == counterValue) {
              this.allowListenersProcessing = false;
              try {
                if (!sliderVolume.getValueIsAdjusting()) {
                  labelApplicationName.setIcon(APP_ICON_CONNECTED);
                  labelApplicationName.setToolTipText("KODI is connected");
                  setEnableComponents(true);
                  if (properties.getVolume() == null) {
                    sliderVolume.setEnabled(false);
                  } else {
                    sliderVolume.setEnabled(true);
                    sliderVolume.setValue(properties.getVolume().intValue());
                  }
                }
                buttonMute.setSelected(properties.getMuted());
              } finally {
                this.allowListenersProcessing = true;
              }
            }
          });
        } catch (Throwable thr) {
          LOGGER.warn("Can't get application properties: {}", thr.getMessage());
          SwingUtilities.invokeLater(() -> {
            labelApplicationName.setIcon(APP_ICON_NOTCONNECTED);
            labelApplicationName.setToolTipText("KODI is not connected");
            setEnableComponents(false);
          });
        }
      }
    });
  }

  private void setEnableComponents(final boolean enable) {
    this.sliderVolume.setEnabled(enable);
    this.buttonMute.setEnabled(enable);
    this.buttonReboot.setEnabled(enable);
    this.buttonShutdown.setEnabled(enable);

    for (final Component c : this.panelControlButtons.getComponents()) {
      if (c instanceof JButton) {
        c.setEnabled(enable);
      }
    }

    for (final Component c : this.panelCommonControlButtons.getComponents()) {
      if (c instanceof JButton) {
        c.setEnabled(enable);
      }
    }
  }

  private void showAgreedVolume(final long agreedValue) {
    this.allowListenersProcessing = false;
    try {
      this.sliderVolume.setValue((int) agreedValue);
    } finally {
      this.allowListenersProcessing = true;
      this.ignoreRefresh = false;
    }
  }

  private void sendInputExecuteAction(final ExecuteAction action) {
    this.runOnKodi("send input execute action " + action,
        service -> service.sendInputExecuteAction(action));
  }

  private void sendControlEvent(final KodiService.Control event, final Object... args) {
    this.runOnKodi("send control event " + event,
        service -> service.sendControlEvent(event, args));
  }

  private void runOnKodi(final String action, final KodiCall call) {
    this.runOnKodi(action, call, () -> {
    });
  }

  private void runOnKodi(final String action, final KodiCall call, final Runnable onFailure) {
    if (this.scheduledExecutor.isShutdown()) {
      onFailure.run();
      return;
    }
    this.scheduledExecutor.execute(() -> {
      try {
        call.accept(
            new KodiService(this.makeKodiAddress(), this.preferences.getJsonRequestTimeout()));
      } catch (Throwable failure) {
        LOGGER.error("Can't {}: {}", action, failure.getMessage());
        onFailure.run();
      }
    });
  }

  @FunctionalInterface
  private interface KodiCall {
    void accept(KodiService service) throws Throwable;
  }

  @SuppressWarnings("unchecked")
  private void initComponents() {
    java.awt.GridBagConstraints gridBagConstraints;

    labelApplicationName = new javax.swing.JLabel();
    sliderVolume = new javax.swing.JSlider();
    jPanel1 = new javax.swing.JPanel();
    buttonMute = new javax.swing.JToggleButton();
    filler1 =
        new javax.swing.Box.Filler(new java.awt.Dimension(32, 0), new java.awt.Dimension(32, 0),
            new java.awt.Dimension(32, 32767));
    panelControlButtons = new javax.swing.JPanel();
    buttonSendText = new javax.swing.JButton();
    buttonUp = new javax.swing.JButton();
    buttonShowContextMenu = new javax.swing.JButton();
    buttonLeft = new javax.swing.JButton();
    buttonSelect = new javax.swing.JButton();
    buttonRight = new javax.swing.JButton();
    buttonBack = new javax.swing.JButton();
    buttonDown = new javax.swing.JButton();
    buttonHome = new javax.swing.JButton();
    panelCommonControlButtons = new javax.swing.JPanel();
    buttonChangeRatio = new javax.swing.JButton();
    buttonZoomIn = new javax.swing.JButton();
    buttonZoomOut = new javax.swing.JButton();
    filler2 =
        new javax.swing.Box.Filler(new java.awt.Dimension(32, 0), new java.awt.Dimension(32, 0),
            new java.awt.Dimension(32, 32767));
    buttonReboot = new javax.swing.JButton();
    buttonShutdown = new javax.swing.JButton();

    setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
    setLayout(new java.awt.GridBagLayout());

    labelApplicationName.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    labelApplicationName.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/64_app_icon.png")));
    labelApplicationName.setToolTipText("Checking");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 8);
    add(labelApplicationName, gridBagConstraints);

    sliderVolume.setMinorTickSpacing(5);
    sliderVolume.setPaintLabels(true);
    sliderVolume.setPaintTicks(true);
    sliderVolume.setValue(100);
    sliderVolume.setBorder(javax.swing.BorderFactory.createTitledBorder("Volume"));
    sliderVolume.addMouseListener(new java.awt.event.MouseAdapter() {
      public void mousePressed(java.awt.event.MouseEvent evt) {
        sliderVolumeMousePressed(evt);
      }

      public void mouseClicked(java.awt.event.MouseEvent evt) {
        sliderVolumeMouseClicked(evt);
      }
    });
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.weightx = 1000.0;
    add(sliderVolume, gridBagConstraints);

    jPanel1.setOpaque(false);

    buttonMute.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/32_sound.png")));
    buttonMute.setToolTipText("Mute");
    buttonMute.setRolloverEnabled(false);
    buttonMute.setSelectedIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_sound_mute.png")));
    jPanel1.add(buttonMute);
    jPanel1.add(filler1);

    panelControlButtons.setBorder(javax.swing.BorderFactory.createEtchedBorder());
    panelControlButtons.setLayout(new java.awt.GridBagLayout());

    buttonSendText.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/text.png")));
    buttonSendText.setToolTipText("SEND TEXT");
    buttonSendText.setFocusable(false);
    buttonSendText.addActionListener(this::buttonSendTextActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    panelControlButtons.add(buttonSendText, gridBagConstraints);

    buttonUp.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/bullet_arrow_up.png")));
    buttonUp.setToolTipText("UP");
    buttonUp.setFocusable(false);
    buttonUp.addActionListener(this::buttonUpActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 0;
    panelControlButtons.add(buttonUp, gridBagConstraints);

    buttonShowContextMenu.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/menu.png")));
    buttonShowContextMenu.setToolTipText("CONTEXT MENU");
    buttonShowContextMenu.setFocusable(false);
    buttonShowContextMenu.addActionListener(this::buttonShowContextMenuActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 0;
    panelControlButtons.add(buttonShowContextMenu, gridBagConstraints);

    buttonLeft.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/bullet_arrow_left.png")));
    buttonLeft.setToolTipText("LEFT");
    buttonLeft.setFocusable(false);
    buttonLeft.addActionListener(this::buttonLeftActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 1;
    panelControlButtons.add(buttonLeft, gridBagConstraints);

    buttonSelect.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/bullet_green.png")));
    buttonSelect.setToolTipText("SELECT");
    buttonSelect.setFocusable(false);
    buttonSelect.addActionListener(this::buttonSelectActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 1;
    panelControlButtons.add(buttonSelect, gridBagConstraints);

    buttonRight.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/bullet_arrow_right.png")));
    buttonRight.setToolTipText("RIGHT");
    buttonRight.setFocusable(false);
    buttonRight.addActionListener(this::buttonRightActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 1;
    panelControlButtons.add(buttonRight, gridBagConstraints);

    buttonBack.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/button_navigation_back.png")));
    buttonBack.setToolTipText("BACK");
    buttonBack.setFocusable(false);
    buttonBack.addActionListener(this::buttonBackActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 2;
    panelControlButtons.add(buttonBack, gridBagConstraints);

    buttonDown.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/bullet_arrow_down.png")));
    buttonDown.setToolTipText("DOWN");
    buttonDown.setFocusable(false);
    buttonDown.addActionListener(this::buttonDownActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 2;
    panelControlButtons.add(buttonDown, gridBagConstraints);

    buttonHome.setIcon(new javax.swing.ImageIcon(getClass().getResource("/icons/home_page.png")));
    buttonHome.setToolTipText("HOME");
    buttonHome.setFocusable(false);
    buttonHome.addActionListener(this::buttonHomeActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 2;
    panelControlButtons.add(buttonHome, gridBagConstraints);

    jPanel1.add(panelControlButtons);

    panelCommonControlButtons.setBorder(javax.swing.BorderFactory.createEtchedBorder());
    panelCommonControlButtons.setLayout(new java.awt.GridBagLayout());

    buttonChangeRatio.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/16_ico_ratio.png")));
    buttonChangeRatio.setToolTipText("Change aspect ratio");
    buttonChangeRatio.setFocusable(false);
    buttonChangeRatio.addActionListener(this::buttonChangeRatioActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    panelCommonControlButtons.add(buttonChangeRatio, gridBagConstraints);

    buttonZoomIn.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/16_zoom_in.png")));
    buttonZoomIn.setToolTipText("Zoom In");
    buttonZoomIn.setFocusable(false);
    buttonZoomIn.addActionListener(this::buttonZoomInActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 1;
    panelCommonControlButtons.add(buttonZoomIn, gridBagConstraints);

    buttonZoomOut.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/16_zoom_out.png")));
    buttonZoomOut.setToolTipText("Zoom Out");
    buttonZoomOut.setFocusable(false);
    buttonZoomOut.addActionListener(this::buttonZoomOutActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 2;
    panelCommonControlButtons.add(buttonZoomOut, gridBagConstraints);

    jPanel1.add(panelCommonControlButtons);
    jPanel1.add(filler2);

    buttonReboot.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_control_repeat_blue.png")));
    buttonReboot.setToolTipText("Reboot");
    buttonReboot.setFocusable(false);
    buttonReboot.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    buttonReboot.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jPanel1.add(buttonReboot);

    buttonShutdown.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_control_power_blue.png")));
    buttonShutdown.setToolTipText("Shutdown");
    buttonShutdown.setFocusable(false);
    buttonShutdown.setHorizontalTextPosition(javax.swing.SwingConstants.CENTER);
    buttonShutdown.setVerticalTextPosition(javax.swing.SwingConstants.BOTTOM);
    jPanel1.add(buttonShutdown);

    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.anchor = java.awt.GridBagConstraints.EAST;
    add(jPanel1, gridBagConstraints);
  }

  private void buttonSendTextActionPerformed(java.awt.event.ActionEvent evt) {
    final String text = JOptionPane.showInputDialog(this.parent, "Enter text line", "Send text",
        JOptionPane.PLAIN_MESSAGE);
    if (text != null) {
      sendControlEvent(KodiService.Control.SEND_TEXT, text);
    }
  }

  private void buttonUpActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.UP);
  }

  private void buttonLeftActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.LEFT);
  }

  private void buttonSelectActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.SELECT);
  }

  private void buttonRightActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.RIGHT);
  }

  private void buttonBackActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.BACK);
  }

  private void buttonDownActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.DOWN);
  }

  private void buttonHomeActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.HOME);
  }

  private void buttonShowContextMenuActionPerformed(java.awt.event.ActionEvent evt) {
    sendControlEvent(KodiService.Control.CONTEXT_MENU);
  }

  private void sliderVolumeMouseClicked(java.awt.event.MouseEvent evt) {
    this.updateStatusCounter.incrementAndGet();
    final JSlider sourceSlider = (JSlider) evt.getSource();
    final BasicSliderUI bsu = (BasicSliderUI) sourceSlider.getUI();
    final int value = bsu.valueForXPosition(evt.getX());
    sourceSlider.setValue(value);
  }

  private void sliderVolumeMousePressed(java.awt.event.MouseEvent evt) {
    this.updateStatusCounter.incrementAndGet();
  }

  private void buttonChangeRatioActionPerformed(java.awt.event.ActionEvent evt) {
    this.sendInputExecuteAction(ExecuteAction.ASPECTRATIO);
  }

  private void buttonZoomInActionPerformed(java.awt.event.ActionEvent evt) {
    this.sendInputExecuteAction(ExecuteAction.ZOOMIN);
  }

  private void buttonZoomOutActionPerformed(java.awt.event.ActionEvent evt) {
    this.sendInputExecuteAction(ExecuteAction.ZOOMOUT);
  }
}
