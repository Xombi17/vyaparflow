import { describe, expect, it } from "vitest";
import { isSignedInUi } from "../auth";

describe("isSignedInUi", () => {
  it("treats verified user mode as signed in regardless of hint", () => {
    expect(isSignedInUi("user", false)).toBe(true);
    expect(isSignedInUi("user", true)).toBe(true);
  });

  it("keeps signed-in CTA during loading when a session hint exists", () => {
    expect(isSignedInUi("loading", true)).toBe(true);
    expect(isSignedInUi("loading", false)).toBe(false);
  });

  it("shows login CTA once signedOut is confirmed even if hint was stale", () => {
    expect(isSignedInUi("signedOut", true)).toBe(false);
    expect(isSignedInUi("signedOut", false)).toBe(false);
  });
});
