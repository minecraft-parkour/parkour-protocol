package org.mcpk.protocol.client.common;

import org.mcpk.protocol.core.ParkourProtocol;
import org.mcpk.protocol.core.ProtocolLogger;
import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.model.LoginRejectionReason;
import org.mcpk.protocol.core.packet.WirePacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.ParkourLeavePacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;
import org.mcpk.protocol.core.packet.handshake.ClientLoginPacket;
import org.mcpk.protocol.core.packet.handshake.ServerHelloPacket;
import org.mcpk.protocol.core.packet.handshake.ServerLoginResultPacket;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClientParkourProtocolServiceTest {

  private static final String CUSTOM = "test:custom";

  private TestService service;
  private List<ParkourLeavePacket> handled;

  @BeforeEach
  void setUp() {
    this.service = new TestService();
    this.handled = new ArrayList<>();
    this.service.registerHandler(ParkourLeavePacket.class, this.handled::add);
  }

  private void login() {
    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));
    this.service.handleIncoming(ServerLoginResultPacket.accepted());
  }

  // --- Session lifecycle ---

  @Test
  void noSessionBeforeHandshake() {
    assertNull(this.service.getSession());
    assertFalse(this.service.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
  }

  @Test
  void helloIsAnsweredWithLogin() {
    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));

    assertEquals(1, this.service.dispatched.size());
    WirePacket sent = this.service.dispatched.get(0);
    assertInstanceOf(ClientLoginPacket.class, sent);
    assertEquals(ParkourProtocol.VERSION, ((ClientLoginPacket) sent).getProtocolVersion());
    assertNull(this.service.getSession());
  }

  @Test
  void acceptedLoginStartsSession() {
    login();

    ClientSession session = this.service.getSession();
    assertNotNull(session);
    assertEquals(Collections.singletonList(session), this.service.started);
  }

  @Test
  void rejectedLoginStartsNoSession() {
    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));
    this.service.handleIncoming(ServerLoginResultPacket.rejected(LoginRejectionReason.SERVER_OUTDATED));

    assertNull(this.service.getSession());
    assertTrue(this.service.started.isEmpty());
    assertEquals(Collections.singletonList(LoginRejectionReason.SERVER_OUTDATED), this.service.rejections);
  }

  @Test
  void rejectedLoginEndsExistingSession() {
    login();

    this.service.handleIncoming(ServerLoginResultPacket.rejected(LoginRejectionReason.CLIENT_OUTDATED));

    assertNull(this.service.getSession());
  }

  @Test
  void helloEndsExistingSession() {
    login();

    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));

    assertNull(this.service.getSession());
  }

  @Test
  void endSessionClearsSession() {
    login();

    this.service.endSession();

    assertNull(this.service.getSession());
    assertFalse(this.service.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
  }

  @Test
  void newSessionDoesNotCarryOverState() {
    login();
    this.service.handleIncoming(new GrantPermissionPacket(CUSTOM));
    ClientSession first = this.service.getSession();

    login();

    ClientSession second = this.service.getSession();
    assertNotNull(second);
    assertNotSame(first, second);
    assertFalse(second.hasPermission(CUSTOM));
    assertEquals(CommonPermissions.DEFAULTS, second.getPermissions());
  }

  // --- Session listeners ---

  @Test
  void listenerIsToldAboutSessionStart() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);

    login();

    assertEquals(Collections.singletonList("start"), listener.events);
    assertSame(this.service.getSession(), listener.sessions.get(0));
    assertTrue(listener.sessionSetDuringEvent.get(0));
  }

  @Test
  void listenerIsToldAboutSessionEndOnDisconnect() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);
    login();
    ClientSession session = this.service.getSession();

    this.service.endSession();

    assertEquals(Arrays.asList("start", "end"), listener.events);
    assertSame(session, listener.sessions.get(1));
    assertFalse(listener.sessionSetDuringEvent.get(1));
  }

  @Test
  void listenerIsToldAboutSessionEndOnNewHandshake() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);
    login();

    login();

    assertEquals(Arrays.asList("start", "end", "start"), listener.events);
    assertNotSame(listener.sessions.get(1), listener.sessions.get(2));
  }

  @Test
  void listenerIsToldAboutSessionEndOnRejectedLogin() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);
    login();

    this.service.handleIncoming(ServerLoginResultPacket.rejected(LoginRejectionReason.CLIENT_OUTDATED));

    assertEquals(Arrays.asList("start", "end"), listener.events);
  }

  @Test
  void loginWithoutHelloEndsReplacedSession() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);
    login();
    ClientSession first = this.service.getSession();

    this.service.handleIncoming(ServerLoginResultPacket.accepted());

    assertEquals(Arrays.asList("start", "end", "start"), listener.events);
    assertSame(first, listener.sessions.get(1));
  }

  @Test
  void sessionEndsOnlyOnce() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);
    login();

    this.service.endSession();
    this.service.endSession();
    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));

    assertEquals(Arrays.asList("start", "end"), listener.events);
  }

  @Test
  void noEndWithoutSession() {
    RecordingListener listener = new RecordingListener(this.service);
    this.service.registerSessionListener(listener);

    this.service.endSession();
    this.service.handleIncoming(ServerLoginResultPacket.rejected(LoginRejectionReason.SERVER_OUTDATED));

    assertTrue(listener.events.isEmpty());
  }

  @Test
  void failingListenerDoesNotStopOthers() {
    this.service.failOnError = false;
    this.service.registerSessionListener(new ClientSessionListener() {
      @Override
      public void onSessionStart(ClientSession session) {
        throw new IllegalStateException("boom");
      }

      @Override
      public void onSessionEnd(ClientSession session) {
        throw new IllegalStateException("boom");
      }
    });
    RecordingListener second = new RecordingListener(this.service);
    this.service.registerSessionListener(second);

    login();
    this.service.endSession();

    assertEquals(Arrays.asList("start", "end"), second.events);
    assertEquals(2, this.service.errors.size());
    assertNull(this.service.getSession());
  }

  // --- Packets outside a session ---

  @Test
  void packetWithinSessionReachesHandlers() {
    login();
    ParkourLeavePacket packet = new ParkourLeavePacket();

    this.service.handleIncoming(packet);

    assertEquals(Collections.singletonList(packet), this.handled);
  }

  @Test
  void packetBeforeHandshakeIsDropped() {
    this.service.handleIncoming(new ParkourLeavePacket());

    assertTrue(this.handled.isEmpty());
    assertEquals(1, this.service.warnings.size());
    assertTrue(this.service.warnings.get(0).contains("outside of a session"));
  }

  @Test
  void packetAfterHelloBeforeLoginResultIsDropped() {
    this.service.handleIncoming(new ServerHelloPacket(ParkourProtocol.VERSION));

    this.service.handleIncoming(new ParkourLeavePacket());

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void packetAfterRejectedLoginIsDropped() {
    this.service.handleIncoming(ServerLoginResultPacket.rejected(LoginRejectionReason.CLIENT_OUTDATED));

    this.service.handleIncoming(new ParkourLeavePacket());

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void packetAfterSessionEndIsDropped() {
    login();
    this.service.endSession();

    this.service.handleIncoming(new ParkourLeavePacket());

    assertTrue(this.handled.isEmpty());
  }

  @Test
  void grantOutsideSessionIsDropped() {
    List<GrantPermissionPacket> grants = new ArrayList<>();
    this.service.registerHandler(GrantPermissionPacket.class, grants::add);

    this.service.handleIncoming(new GrantPermissionPacket(CUSTOM));
    login();

    assertTrue(grants.isEmpty());
    assertFalse(this.service.hasPermission(CUSTOM));
  }

  // --- Permission updates ---

  @Test
  void sessionStartsWithDefaultPermissions() {
    login();

    ClientSession session = this.service.getSession();
    assertNotNull(session);
    assertEquals(CommonPermissions.DEFAULTS, session.getPermissions());
    assertTrue(this.service.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    assertFalse(this.service.hasPermission(CommonPermissions.EXECUTE_MACROS));
  }

  @Test
  void grantAddsPermission() {
    login();

    this.service.handleIncoming(new GrantPermissionPacket(CommonPermissions.EXECUTE_MACROS));

    assertTrue(this.service.hasPermission(CommonPermissions.EXECUTE_MACROS));
  }

  @Test
  void revokeRemovesGrantedPermission() {
    login();
    this.service.handleIncoming(new GrantPermissionPacket(CUSTOM));

    this.service.handleIncoming(new RevokePermissionPacket(CUSTOM));

    assertFalse(this.service.hasPermission(CUSTOM));
  }

  @Test
  void defaultPermissionCanBeRevoked() {
    login();

    this.service.handleIncoming(new RevokePermissionPacket(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));

    assertFalse(this.service.hasPermission(CommonPermissions.HIGHLIGHT_LANDING_BLOCKS));
    assertTrue(this.service.getSession().getPermissions().isEmpty());
  }

  @Test
  void revokingUnheldPermissionIsHarmless() {
    login();

    this.service.handleIncoming(new RevokePermissionPacket(CUSTOM));

    assertEquals(CommonPermissions.DEFAULTS, this.service.getSession().getPermissions());
  }

  @Test
  void handlerSeesUpdatedPermissions() {
    login();
    List<Boolean> heldDuringGrant = new ArrayList<>();
    List<Boolean> heldDuringRevoke = new ArrayList<>();
    this.service.registerHandler(GrantPermissionPacket.class,
      packet -> heldDuringGrant.add(this.service.hasPermission(packet.getPermission())));
    this.service.registerHandler(RevokePermissionPacket.class,
      packet -> heldDuringRevoke.add(this.service.hasPermission(packet.getPermission())));

    this.service.handleIncoming(new GrantPermissionPacket(CUSTOM));
    this.service.handleIncoming(new RevokePermissionPacket(CUSTOM));

    assertEquals(Collections.singletonList(true), heldDuringGrant);
    assertEquals(Collections.singletonList(false), heldDuringRevoke);
  }

  @Test
  void permissionsViewIsUnmodifiable() {
    login();

    assertThrows(UnsupportedOperationException.class,
      () -> this.service.getSession().getPermissions().add(CUSTOM));
  }

  // --- Handlers ---

  @Test
  void failingHandlerDoesNotStopOthers() {
    login();
    this.service.failOnError = false;
    List<ParkourLeavePacket> second = new ArrayList<>();
    this.service.registerHandler(ParkourLeavePacket.class, packet -> {
      throw new IllegalStateException("boom");
    });
    this.service.registerHandler(ParkourLeavePacket.class, second::add);

    this.service.handleIncoming(new ParkourLeavePacket());

    assertEquals(1, this.handled.size());
    assertEquals(1, second.size());
    assertEquals(1, this.service.errors.size());
  }

  private static final class RecordingListener implements ClientSessionListener {

    final List<String> events = new ArrayList<>();
    final List<ClientSession> sessions = new ArrayList<>();
    final List<Boolean> sessionSetDuringEvent = new ArrayList<>();
    private final TestService service;

    RecordingListener(TestService service) {
      this.service = service;
    }

    @Override
    public void onSessionStart(ClientSession session) {
      this.record("start", session);
    }

    @Override
    public void onSessionEnd(ClientSession session) {
      this.record("end", session);
    }

    private void record(String event, ClientSession session) {
      this.events.add(event);
      this.sessions.add(session);
      this.sessionSetDuringEvent.add(this.service.getSession() == session);
    }
  }

  private static final class TestService extends AbstractClientParkourProtocolService {

    final List<String> warnings = new ArrayList<>();
    final List<String> errors = new ArrayList<>();
    final List<WirePacket> dispatched = new ArrayList<>();
    final List<ClientSession> started = new ArrayList<>();
    final List<@Nullable LoginRejectionReason> rejections = new ArrayList<>();
    boolean failOnError = true;

    @Override
    protected ProtocolLogger logger() {
      return new ProtocolLogger() {
        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message) {
          TestService.this.warnings.add(message);
        }

        @Override
        public void error(String message, @Nullable Throwable throwable) {
          if (TestService.this.failOnError) {
            fail(message, throwable);
          }
          TestService.this.errors.add(message);
        }
      };
    }

    @Override
    protected void dispatch(WirePacket packet) {
      this.dispatched.add(packet);
    }

    @Override
    protected void onSessionStart(ClientSession session) {
      this.started.add(session);
    }

    @Override
    protected void onLoginRejected(@Nullable LoginRejectionReason reason) {
      this.rejections.add(reason);
    }
  }
}
