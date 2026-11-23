package org.mcpk.protocol.e2e;

import org.mcpk.protocol.core.model.CommonPermissions;
import org.mcpk.protocol.core.packet.ClientboundPacket;
import org.mcpk.protocol.core.packet.clientbound.GrantPermissionPacket;
import org.mcpk.protocol.core.packet.clientbound.RevokePermissionPacket;

import java.util.ArrayList;
import java.util.List;

/// Client-side check of the [E2EScenario]: compares every received packet with the expected one
/// at the same position, and checks that the session reflects permission changes by the time a
/// handler runs.
///
/// A new session restarts the check, and so does the scenario's first packet once the scenario
/// is complete, so the server can replay it with `/e2e`.
/// Only touched from the client thread, which is where handlers run.
public final class E2EReport {

  private final List<String> expected = E2EScenario.expected();
  private final List<String> problems = new ArrayList<>();

  private Object session;
  private int received;

  /// Records a received packet.
  ///
  /// @param packet           the packet a handler received
  /// @param session          the service's current session, to notice when a new one started
  /// @param macrosPermission whether the service reports [CommonPermissions#EXECUTE_MACROS] as held
  /// @return a one-line result for this packet, e.g. for the chat
  public String record(ClientboundPacket packet, Object session, boolean macrosPermission) {
    String actual = E2EScenario.describe(packet);
    boolean replay = this.received >= this.expected.size() && this.expected.get(0).equals(actual);
    if (session != this.session || replay) {
      this.session = session;
      this.received = 0;
      this.problems.clear();
    }

    int index = this.received++;
    String result;
    if (index >= this.expected.size()) {
      result = "unexpected extra packet #" + (index + 1) + ": " + actual;
    } else if (!this.expected.get(index).equals(actual)) {
      result = "packet #" + (index + 1) + " differs\n  expected: " + this.expected.get(index) + "\n  actual:   " + actual;
    } else {
      result = null;
    }

    if (result == null && packet instanceof GrantPermissionPacket && !macrosPermission) {
      result = "permission was granted, but the session does not hold it";
    }
    if (result == null && packet instanceof RevokePermissionPacket && macrosPermission) {
      result = "permission was revoked, but the session still holds it";
    }

    if (result != null) {
      this.problems.add(result);
      return "FAIL " + result;
    }
    return "ok #" + (index + 1) + "/" + this.expected.size() + " " + E2EScenario.shortName(packet);
  }

  /// @return whether the full scenario arrived without problems
  public boolean passed() {
    return this.problems.isEmpty() && this.received == this.expected.size();
  }

  /// @return the overall result, e.g. for the chat
  public String summary() {
    if (this.received == 0) {
      return "no scenario packets received yet";
    }
    if (passed()) {
      return "PASS: all " + this.expected.size() + " scenario packets arrived with the right content";
    }
    if (this.problems.isEmpty()) {
      return "PENDING: " + this.received + "/" + this.expected.size() + " scenario packets received so far";
    }
    return "FAIL: " + this.problems.size() + " problem(s), " + this.received + "/" + this.expected.size()
      + " packets received; first: " + this.problems.get(0);
  }
}
