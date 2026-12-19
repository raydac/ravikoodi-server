package com.igormaznitsa.ravikoodi;

import com.igormaznitsa.ravikoodi.kodijsonapi.ActivePlayerInfo;
import com.igormaznitsa.ravikoodi.kodijsonapi.AudioStream;
import com.igormaznitsa.ravikoodi.kodijsonapi.PlayerProperties;
import com.igormaznitsa.ravikoodi.kodijsonapi.PlayerSeekResult;
import com.igormaznitsa.ravikoodi.kodijsonapi.PlaylistFileItem;
import com.igormaznitsa.ravikoodi.kodijsonapi.Subtitle;
import com.igormaznitsa.ravikoodi.kodijsonapi.Time;
import java.awt.Font;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.InputStream;
import java.time.Duration;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.DefaultComboBoxModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlayerPanel extends javax.swing.JPanel {

  private static final Logger LOGGER = LoggerFactory.getLogger(PlayerPanel.class);
  private static final AtomicLong playerInternalIdCounter = new AtomicLong(1000L);
  private static final String[] DETAIL_PROPERTIES = {
      "percentage",
      "time",
      "totaltime",
      "speed",
      "audiostreams",
      "currentaudiostream",
      "subtitles",
      "currentsubtitle",
      "subtitleenabled"
  };
  private static final String[] PROGRESS_PROPERTIES = {
      "percentage",
      "time",
      "totaltime",
      "speed",
      "subtitleenabled"
  };
  private static final Font DIGIFONT;

  static {
    Font font;

    try (InputStream fontStream = PlayerPanel.class.getClassLoader()
        .getResourceAsStream("fonts/digi.ttf")) {
      font = Font.createFont(Font.TRUETYPE_FONT, fontStream);
    } catch (Exception ex) {
      LOGGER.error("Can't load DIGIFONT from resources", ex);
      font = Font.getFont(Font.MONOSPACED);
    }

    DIGIFONT = font;
  }

  private final KodiComm kodiComm;
  private final ActivePlayerInfo playerInfo;
  private final ScheduledExecutorService executors;
  private final AtomicBoolean fullPlayerDataRefresh = new AtomicBoolean(true);
  private final AtomicLong refreshSeq = new AtomicLong();
  private final AtomicReference<String> displayedItemKey = new AtomicReference<>("");
  private final AtomicLong speed = new AtomicLong();
  private final AtomicReference<Subtitle> lastDetectedSubtitle = new AtomicReference<>();
  private final AtomicReference<AudioStream> lastDetectedAudiostream = new AtomicReference<>();
  private final AtomicReference<PlayerProperties> lastProperties = new AtomicReference<>();
  private final Icon ICO_MOVIE = new ImageIcon(Utils.loadImage("32_movies.png"));
  private final Icon ICO_MUSIC = new ImageIcon(Utils.loadImage("32_music.png"));
  private final Icon ICO_PICTURE = new ImageIcon(Utils.loadImage("32_picture.png"));
  private final Icon ICO_BIG_PLAY = new ImageIcon(Utils.loadImage("32_control_play_blue.png"));
  private final Icon ICO_BIG_PAUSE = new ImageIcon(Utils.loadImage("32_control_pause_blue.png"));
  private final AtomicLong updateStatusCounter = new AtomicLong();
  private final MainFrame parent;
  private final long internalId = playerInternalIdCounter.getAndIncrement();
  private final AtomicBoolean paused = new AtomicBoolean();
  private volatile boolean enableListeners = true;
  private volatile boolean ignoreRefresh = false;
  private javax.swing.JButton buttonClose;
  private javax.swing.JButton buttonIncreaseSpeed;
  private javax.swing.JButton buttonPausePlay;
  private javax.swing.JButton buttonSpeedDecrease;
  private javax.swing.JCheckBox checkboxSubtitleEabled;
  private javax.swing.JComboBox<com.igormaznitsa.ravikoodi.kodijsonapi.AudioStream> comboAudio;
  private javax.swing.JComboBox<com.igormaznitsa.ravikoodi.kodijsonapi.Subtitle> comboSubtitle;
  private javax.swing.Box.Filler filler1;
  private javax.swing.Box.Filler filler3;
  private javax.swing.JLabel jLabel1;
  private javax.swing.JLabel jLabel2;
  private javax.swing.JLabel labelEndTime;
  private javax.swing.JLabel labelSpeed;
  private javax.swing.JLabel labelStartTime;
  private javax.swing.JLabel labelTitle;
  private javax.swing.JPanel panelControlButton;
  private javax.swing.JPanel panelOptions;
  private javax.swing.JPanel panelProgress;
  private javax.swing.JProgressBar progressTime;
  private com.igormaznitsa.ravikoodi.Ruler ruler1;
  private com.igormaznitsa.ravikoodi.Ruler ruler2;

  public PlayerPanel(final MainFrame parent, final ActivePlayerInfo playerInfo,
                     final ScheduledExecutorService executors, final KodiComm kodiComm) {
    super();
    initComponents();

    this.labelTitle.setFont(this.labelTitle.getFont()
        .deriveFont(Font.BOLD, this.labelTitle.getFont().getSize2D() * 1.5f));

    Font font = DIGIFONT.deriveFont(Font.PLAIN, this.progressTime.getFont().getSize2D() * 1.5f);

    this.progressTime.setFont(font.deriveFont(Font.BOLD));
    this.labelStartTime.setFont(font);
    this.labelEndTime.setFont(font);

    this.progressTime.revalidate();
    this.labelStartTime.revalidate();
    this.labelEndTime.revalidate();

    this.doLayout();

    this.parent = parent;
    this.executors = executors;
    this.kodiComm = kodiComm;
    this.playerInfo = playerInfo;

    final String playerType = playerInfo.getType();

    if ("video".equalsIgnoreCase(playerType)) {
      this.labelTitle.setIcon(ICO_MOVIE);
      this.labelTitle.setToolTipText("Video");
    } else if ("picture".equalsIgnoreCase(playerType)) {
      this.labelTitle.setIcon(ICO_PICTURE);
      this.labelTitle.setToolTipText("Picture");
    } else if ("audio".equalsIgnoreCase(playerType)) {
      this.labelTitle.setIcon(ICO_MUSIC);
      this.labelTitle.setToolTipText("Audio");
    } else {
      LOGGER.warn("Detected unknown player type '{}'", playerType);
      this.labelTitle.setIcon(null);
      this.labelTitle.setToolTipText(playerType);
    }

    this.progressTime.addMouseListener(new MouseAdapter() {
      final int defaultDismissTimeout = ToolTipManager.sharedInstance().getDismissDelay();
      final int dismissDelayMinutes = (int) TimeUnit.MINUTES.toMillis(10); // 10 minutes

      @Override
      public void mouseEntered(MouseEvent me) {
        ToolTipManager.sharedInstance().setDismissDelay(dismissDelayMinutes);
        showProgressAtPoint(me.getPoint(), true);
      }

      @Override
      public void mouseExited(MouseEvent me) {
        ToolTipManager.sharedInstance().setDismissDelay(defaultDismissTimeout);
        showProgressAtPoint(me.getPoint(), false);
      }
    });
  }

  static String playingItemKey(final PlaylistFileItem item) {
    if (item == null) {
      return "";
    }
    return String.join("\u0000", text(item.getFile()), text(item.getLabel()), text(item.getType()));
  }

  static String playingItemTitle(final PlaylistFileItem item) {
    if (item == null) {
      return "......";
    }
    if (!text(item.getLabel()).isBlank()) {
      return item.getLabel();
    }
    final String file = text(item.getFile());
    final int slash = Math.max(file.lastIndexOf('/'), file.lastIndexOf('\\'));
    final String name = slash >= 0 && slash < file.length() - 1 ? file.substring(slash + 1) : file;
    return name.isBlank() ? "......" : name;
  }

  private static String text(final String value) {
    return value == null ? "" : value;
  }

  static boolean subtitleTrackChoiceEnabled(final int subtitleCount,
                                            final boolean subtitlesEnabled) {
    return subtitleCount > 1 && subtitlesEnabled;
  }

  public boolean isPaused() {
    return this.paused.get();
  }

  public long getPlayerId() {
    return this.playerInfo.getPlayerid();
  }

  public void dispose() {
  }

  private void focusSelectedSubtitle(final Subtitle subtitle, final boolean enabled) {
    this.comboSubtitle.setSelectedItem(subtitle);
    this.showSubtitleEnabled(enabled);
  }

  private void showSubtitleEnabled(final boolean enabled) {
    this.checkboxSubtitleEabled.setSelected(enabled);
    this.syncSubtitleTrackChoice();
  }

  private void syncSubtitleTrackChoice() {
    this.comboSubtitle.setEnabled(subtitleTrackChoiceEnabled(
        this.comboSubtitle.getModel().getSize(),
        this.checkboxSubtitleEabled.isSelected()));
  }

  private void focusSelectedAudiostream(final AudioStream audioStream) {
    this.comboAudio.setSelectedItem(audioStream);
  }

  public void refresh() {
    if (this.ignoreRefresh || this.executors.isShutdown()) {
      return;
    }

    final long generation = this.updateStatusCounter.get();
    final long seq = this.refreshSeq.incrementAndGet();
    this.executors.submit(() -> this.loadPlayerState(generation, seq));
  }

  public void notifyFullDataRefresh() {
    this.fullPlayerDataRefresh.set(true);
    this.refresh();
    if (!this.executors.isShutdown()) {
      this.executors.schedule(this::refresh, 400L, TimeUnit.MILLISECONDS);
      this.executors.schedule(this::refresh, 1200L, TimeUnit.MILLISECONDS);
    }
  }

  private void loadPlayerState(final long generation, final long seq) {
    final boolean requestedDetails = this.fullPlayerDataRefresh.compareAndSet(true, false);
    try {
      if (this.refreshSeq.get() != seq) {
        this.restoreDetailsRequest(requestedDetails);
        return;
      }

      final PlaylistFileItem item = this.currentItem();
      final String itemKey = playingItemKey(item);
      final boolean itemChanged = !itemKey.equals(this.displayedItemKey.get());
      final boolean loadDetails = itemChanged || requestedDetails;
      final PlayerProperties properties = this.kodiComm.getPlayerProperties(
          this.playerInfo,
          loadDetails ? DETAIL_PROPERTIES : PROGRESS_PROPERTIES);

      if (this.refreshSeq.get() != seq) {
        this.restoreDetailsRequest(requestedDetails);
        return;
      }

      this.lastProperties.set(properties);
      this.paused.set(properties.getSpeed() == 0L);

      SwingUtilities.invokeLater(() -> this.showPlayerState(
          generation,
          seq,
          requestedDetails,
          loadDetails,
          itemKey,
          playingItemTitle(item),
          properties));
    } catch (Throwable thr) {
      this.restoreDetailsRequest(requestedDetails);
      LOGGER.error("Error during player update", thr);
    }
  }

  private void showPlayerState(
      final long generation,
      final long seq,
      final boolean requestedDetails,
      final boolean loadDetails,
      final String itemKey,
      final String title,
      final PlayerProperties properties) {
    if (this.refreshSeq.get() != seq) {
      this.restoreDetailsRequest(requestedDetails);
      return;
    }

    this.enableListeners = false;
    try {
      if (loadDetails) {
        this.applyItemDetails(itemKey, title, properties);
      }
      if (this.updateStatusCounter.get() == generation) {
        this.updateStatusCounter.incrementAndGet();
        this.applyPlaybackPosition(properties);
      }
    } finally {
      this.enableListeners = true;
    }
  }

  private void applyItemDetails(final String itemKey, final String title,
                                final PlayerProperties properties) {
    if (!itemKey.equals(this.displayedItemKey.getAndSet(itemKey))) {
      LOGGER.info("Player {} is now playing '{}'", this.playerInfo.getPlayerid(), title);
    }

    this.labelTitle.setText(title);
    final AudioStream[] audioStreams =
        properties.getAudiostreams() == null ? new AudioStream[0] : properties.getAudiostreams();
    final Subtitle[] subtitles =
        properties.getSubtitles() == null ? new Subtitle[0] : properties.getSubtitles();
    this.comboAudio.setModel(new DefaultComboBoxModel<>(audioStreams));
    this.comboSubtitle.setModel(new DefaultComboBoxModel<>(subtitles));
    this.checkboxSubtitleEabled.setEnabled(this.comboSubtitle.getModel().getSize() > 0);
    this.comboAudio.setEnabled(this.comboAudio.getModel().getSize() > 1);
    this.lastDetectedAudiostream.set(properties.getCurrentaudiostream());
    this.lastDetectedSubtitle.set(properties.getCurrentsubtitle());
    this.focusSelectedAudiostream(properties.getCurrentaudiostream());
    this.focusSelectedSubtitle(properties.getCurrentsubtitle(), properties.isSubtitleenabled());
    this.revalidate();
    this.repaint();
  }

  private void applyPlaybackPosition(final PlayerProperties properties) {
    final Time totalTime = this.playbackTime(properties.getTotaltime());
    final long speed = properties.getSpeed();
    this.speed.set(speed);
    if (totalTime.isZero()) {
      this.progressTime.setIndeterminate(true);
      this.progressTime.setStringPainted(false);
      this.labelEndTime.setText("..:..:......");
      this.labelStartTime.setText("..:..:......");
    } else {
      this.progressTime.setIndeterminate(false);
      this.progressTime.setStringPainted(true);
      this.labelStartTime.setText("00:00:00.000");
      this.labelEndTime.setText(totalTime.toString());
    }
    this.progressTime.setValue((int) Math.round(properties.getPercentage() * 100d));
    this.progressTime.setString(this.playbackTime(properties.getTime()).toString());
    this.showSubtitleEnabled(properties.isSubtitleenabled());
    this.buttonPausePlay.setIcon(speed == 0 ? this.ICO_BIG_PLAY : this.ICO_BIG_PAUSE);
    this.labelSpeed.setText("<html><b>Speed: " + speed + "</b></html>");
  }

  private PlaylistFileItem currentItem() throws Throwable {
    return this.kodiComm.getPlayerItem(this.playerInfo).getItem();
  }

  private Time playbackTime(final Time time) {
    return time == null ? Time.zero() : time;
  }

  private void restoreDetailsRequest(final boolean requestedDetails) {
    if (requestedDetails) {
      this.fullPlayerDataRefresh.set(true);
    }
  }

  @SuppressWarnings("unchecked")
  private void initComponents() {
    java.awt.GridBagConstraints gridBagConstraints;

    filler1 = new javax.swing.Box.Filler(new java.awt.Dimension(0, 0), new java.awt.Dimension(0, 0),
        new java.awt.Dimension(32767, 0));
    buttonClose = new javax.swing.JButton();
    panelOptions = new javax.swing.JPanel();
    jLabel1 = new javax.swing.JLabel();
    comboAudio = new javax.swing.JComboBox<>();
    jLabel2 = new javax.swing.JLabel();
    comboSubtitle = new javax.swing.JComboBox<>();
    filler3 = new javax.swing.Box.Filler(new java.awt.Dimension(0, 0), new java.awt.Dimension(0, 0),
        new java.awt.Dimension(32767, 0));
    panelControlButton = new javax.swing.JPanel();
    buttonSpeedDecrease = new javax.swing.JButton();
    buttonPausePlay = new javax.swing.JButton();
    buttonIncreaseSpeed = new javax.swing.JButton();
    labelSpeed = new javax.swing.JLabel();
    checkboxSubtitleEabled = new javax.swing.JCheckBox();
    labelTitle = new javax.swing.JLabel();
    panelProgress = new javax.swing.JPanel();
    labelStartTime = new javax.swing.JLabel();
    labelEndTime = new javax.swing.JLabel();
    progressTime = new javax.swing.JProgressBar() {
      public Point getToolTipLocation(MouseEvent evt) {
        return new Point(evt.getPoint().x, this.getHeight() - 2);
      }
    };
    ruler1 = new com.igormaznitsa.ravikoodi.Ruler();
    ruler2 = new com.igormaznitsa.ravikoodi.Ruler();

    setBorder(javax.swing.BorderFactory.createCompoundBorder(
        javax.swing.BorderFactory.createLineBorder(new java.awt.Color(0, 0, 0)),
        javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8)));
    setLayout(new java.awt.GridBagLayout());
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    gridBagConstraints.weightx = 1000.0;
    add(filler1, gridBagConstraints);

    buttonClose.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_control_eject_blue.png")));
    buttonClose.setToolTipText("Shutdown the player");
    buttonClose.addActionListener(this::buttonCloseActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.anchor = java.awt.GridBagConstraints.NORTHEAST;
    add(buttonClose, gridBagConstraints);

    panelOptions.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 1, 8, 1));
    panelOptions.setLayout(new java.awt.GridBagLayout());

    jLabel1.setText("Audio:");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 0;
    panelOptions.add(jLabel1, gridBagConstraints);

    comboAudio.setEnabled(false);
    comboAudio.addActionListener(this::comboAudioActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 0;
    panelOptions.add(comboAudio, gridBagConstraints);

    jLabel2.setText("Subtitle:");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 3;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.insets = new java.awt.Insets(0, 16, 0, 0);
    panelOptions.add(jLabel2, gridBagConstraints);

    comboSubtitle.setEnabled(false);
    comboSubtitle.addActionListener(this::comboSubtitleActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 4;
    gridBagConstraints.gridy = 0;
    panelOptions.add(comboSubtitle, gridBagConstraints);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.weightx = 1000.0;
    panelOptions.add(filler3, gridBagConstraints);

    buttonSpeedDecrease.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_control_rewind_blue.png")));
    buttonSpeedDecrease.setToolTipText("Decrease speed");
    buttonSpeedDecrease.addActionListener(this::buttonSpeedDecreaseActionPerformed);
    panelControlButton.add(buttonSpeedDecrease);

    buttonPausePlay.setIcon(
        new javax.swing.ImageIcon(getClass().getResource("/icons/32_control_play_blue.png")));
    buttonPausePlay.setToolTipText("Play/Pause");
    buttonPausePlay.addActionListener(this::buttonPausePlayActionPerformed);
    panelControlButton.add(buttonPausePlay);

    buttonIncreaseSpeed.setIcon(new javax.swing.ImageIcon(
        getClass().getResource("/icons/32_control_fastforward_blue.png")));
    buttonIncreaseSpeed.setToolTipText("Increase speed");
    buttonIncreaseSpeed.addActionListener(this::buttonIncreaseSpeedActionPerformed);
    panelControlButton.add(buttonIncreaseSpeed);

    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    gridBagConstraints.weightx = 1000.0;
    panelOptions.add(panelControlButton, gridBagConstraints);

    labelSpeed.setText("Speed: ---");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 6;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.insets = new java.awt.Insets(0, 16, 0, 8);
    panelOptions.add(labelSpeed, gridBagConstraints);

    checkboxSubtitleEabled.setText("Subtitle enabled");
    checkboxSubtitleEabled.setEnabled(false);
    checkboxSubtitleEabled.addActionListener(this::checkboxSubtitleEabledActionPerformed);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 5;
    gridBagConstraints.gridy = 0;
    panelOptions.add(checkboxSubtitleEabled, gridBagConstraints);

    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 2;
    gridBagConstraints.gridwidth = 3;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    add(panelOptions, gridBagConstraints);

    labelTitle.setText("......");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.gridwidth = 2;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    add(labelTitle, gridBagConstraints);

    panelProgress.setLayout(new java.awt.GridBagLayout());

    labelStartTime.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
    labelStartTime.setText("..:..:..");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.anchor = java.awt.GridBagConstraints.BASELINE;
    gridBagConstraints.insets = new java.awt.Insets(0, 0, 0, 8);
    panelProgress.add(labelStartTime, gridBagConstraints);

    labelEndTime.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
    labelEndTime.setText("..:..:..");
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 2;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.anchor = java.awt.GridBagConstraints.BASELINE;
    gridBagConstraints.insets = new java.awt.Insets(0, 8, 0, 0);
    panelProgress.add(labelEndTime, gridBagConstraints);

    progressTime.setMaximum(10000);
    progressTime.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    progressTime.setFocusable(false);
    progressTime.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
      public void mouseMoved(java.awt.event.MouseEvent evt) {
        progressTimeMouseMoved(evt);
      }
    });
    progressTime.addMouseListener(new java.awt.event.MouseAdapter() {
      public void mouseClicked(java.awt.event.MouseEvent evt) {
        progressTimeMouseClicked(evt);
      }
    });
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.anchor = java.awt.GridBagConstraints.BASELINE;
    gridBagConstraints.weightx = 1000.0;
    panelProgress.add(progressTime, gridBagConstraints);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 2;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.ipady = 8;
    gridBagConstraints.insets = new java.awt.Insets(2, 0, 4, 0);
    panelProgress.add(ruler1, gridBagConstraints);

    ruler2.setDown(false);
    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 1;
    gridBagConstraints.gridy = 0;
    gridBagConstraints.fill = java.awt.GridBagConstraints.BOTH;
    gridBagConstraints.ipady = 8;
    gridBagConstraints.insets = new java.awt.Insets(4, 0, 2, 0);
    panelProgress.add(ruler2, gridBagConstraints);

    gridBagConstraints = new java.awt.GridBagConstraints();
    gridBagConstraints.gridx = 0;
    gridBagConstraints.gridy = 1;
    gridBagConstraints.gridwidth = 3;
    gridBagConstraints.fill = java.awt.GridBagConstraints.HORIZONTAL;
    add(panelProgress, gridBagConstraints);
  }

  private void buttonCloseActionPerformed(java.awt.event.ActionEvent evt) {
    if (JOptionPane.showConfirmDialog(this.parent, "Do you really want to stop the player?",
        "Stop player", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
      executors.submit(() -> {
        try {
          this.kodiComm.doPlayerStop(this.playerInfo);
        } catch (Throwable thr) {
          LOGGER.error("Error during player stop", thr);
        }
      });
    }
  }

  private void buttonSpeedDecreaseActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      executors.submit(() -> {
        try {
          LOGGER.info("Decreasing player {} speed", this);
          this.kodiComm.decPlayerSpeed(playerInfo);
        } catch (Throwable thr) {
          LOGGER.error("Error during player speed decrease", thr);
        }
      });
    }
  }

  private void buttonIncreaseSpeedActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      executors.submit(() -> {
        try {
          LOGGER.info("Increasing player {} speed", this);
          this.kodiComm.incPlayerSpeed(this.playerInfo);
        } catch (Throwable thr) {
          LOGGER.error("Error during player speed increase", thr);
        }
      });
    }
  }

  private void buttonPausePlayActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      executors.submit(() -> {
        try {
          this.kodiComm.doPlayerStartPause(this.playerInfo);
        } catch (Throwable thr) {
          LOGGER.error("Error during player pause/play", thr);
        }
      });
    }
  }

  private void comboAudioActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      final AudioStream newAudioStream = (AudioStream) this.comboAudio.getSelectedItem();
      if (newAudioStream != null && !newAudioStream.equals(this.lastDetectedAudiostream.get())) {
        executors.submit(() -> {
          try {
            LOGGER.info("Trying to change audiostream of '{}' to '{}'", this.playerInfo,
                newAudioStream);
            this.kodiComm.setPlayerAudiostream(this.playerInfo, newAudioStream);
          } catch (Throwable thr) {
            LOGGER.error("Error during set player audiostream", thr);
          }
        });
      }
    }
  }

  private void comboSubtitleActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      final Subtitle newSubtitle = (Subtitle) this.comboSubtitle.getSelectedItem();
      if (newSubtitle != null && !newSubtitle.equals(this.lastDetectedSubtitle.get())) {
        this.sendSubtitleTrack(newSubtitle);
      }
    }
  }

  private void sendSubtitleTrack(final Subtitle subtitle) {
    this.executors.submit(() -> {
      try {
        LOGGER.info("Trying to change subtitle of '{}' to '{}'", this.playerInfo, subtitle);
        this.kodiComm.setPlayerSubtitle(this.playerInfo, subtitle, true);
      } catch (Throwable thr) {
        LOGGER.error("Error during set player subtitle", thr);
      }
    });
  }

  private void sendSubtitleVisible(final boolean visible) {
    this.executors.submit(() -> {
      try {
        LOGGER.info("Trying to change subtitle visibility of '{}' to {}", this.playerInfo, visible);
        this.kodiComm.setPlayerSubtitleVisible(this.playerInfo, visible);
      } catch (Throwable thr) {
        LOGGER.error("Error during set player subtitle visibility", thr);
      }
    });
  }

  private void checkboxSubtitleEabledActionPerformed(java.awt.event.ActionEvent evt) {
    if (this.enableListeners) {
      this.updateStatusCounter.incrementAndGet();
      this.syncSubtitleTrackChoice();
      this.sendSubtitleVisible(this.checkboxSubtitleEabled.isSelected());
    }
  }

  private void progressTimeMouseMoved(java.awt.event.MouseEvent evt) {
    showProgressAtPoint(evt.getPoint(), true);
  }

  private void progressTimeMouseClicked(java.awt.event.MouseEvent evt) {
    if (this.enableListeners && !this.progressTime.isIndeterminate()) {
      final double position = getProgressPercentAtPoint(evt.getPoint());
      this.updateStatusCounter.incrementAndGet();
      try {
        LOGGER.info("Seek player '{}' position : {}%", this.playerInfo, position);
        final PlayerSeekResult result =
            this.kodiComm.doPlayerSeekPercentage(playerInfo, position * 100.0d);
        this.progressTime.setValue((int) Math.round(result.getPercentage() * 100));
      } catch (Throwable ex) {
        LOGGER.error("Error in player seek: {}", ex.getMessage());
      }
    }
  }

  private double getProgressPercentAtPoint(final Point point) {
    final int width = this.progressTime.getWidth();
    if (width <= 0) {
      return 0.0d;
    }

    return point.getX() / width;
  }

  private void showProgressAtPoint(final Point mousePoint, final boolean show) {
    final PlayerProperties playerProperties = this.lastProperties.get();
    final Time totalTime = playerProperties == null ? null : playerProperties.getTotaltime();

    if (show && totalTime != null && !totalTime.isZero() && !this.progressTime.isIndeterminate()) {
      final double percentage =
          Math.max(0.0d, Math.min(1.0d, this.getProgressPercentAtPoint(mousePoint)));
      final Duration duration = totalTime.asDuration();
      this.progressTime.setToolTipText(Time.formatDuration(
          Duration.ofSeconds(Math.round(duration.toSeconds() * percentage)), false));
    } else {
      this.progressTime.setToolTipText(null);
    }
  }

  @Override
  public String toString() {
    return String.format("playerPanel#%d(%d)", this.internalId, this.getPlayerId());
  }

}
