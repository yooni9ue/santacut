import { afterEach, expect, test } from "vitest";
import { getAdsCohort, initialAdsCohort, readAdsCohort } from "./adsense";

afterEach(() => {
  window.localStorage.clear();
  window.history.replaceState(null, "", "/");
});

test("paid social first visits never enter the ads cohort", () => {
  expect(initialAdsCohort("?utm_medium=paid_social", 0)).toBe("ads_off");
  expect(initialAdsCohort("?utm_medium=PAID_SOCIAL", 0)).toBe("ads_off");
  expect(initialAdsCohort("?utm_medium=organic", 0.1)).toBe("ads_on");
  expect(initialAdsCohort("?utm_medium=organic", 0.9)).toBe("ads_off");
});

test("the first paid visit stays ads off on later visits", () => {
  expect(readAdsCohort()).toBeNull();
  window.history.replaceState(null, "", "/?utm_medium=paid_social");
  expect(getAdsCohort()).toBe("ads_off");
  expect(readAdsCohort()).toBe("ads_off");
  window.history.replaceState(null, "", "/ranking");
  expect(getAdsCohort()).toBe("ads_off");
});
