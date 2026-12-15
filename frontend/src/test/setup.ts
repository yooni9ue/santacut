import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterEach, beforeEach } from "vitest";
import { installIntersectionObserver } from "./intersection";

beforeEach(installIntersectionObserver);
afterEach(cleanup);
