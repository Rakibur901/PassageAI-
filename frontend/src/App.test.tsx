import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import App from "./App";

describe("PassageAI app shell", () => {
  it("shows the foundation areas and information disclaimer", () => {
    render(<App />);

    expect(
      screen.getByRole("heading", { name: "A clearer path to your international goals." }),
    ).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Study destinations" })).toBeInTheDocument();
    expect(screen.getByText(/does not provide legal or medical advice/)).toBeInTheDocument();
  });
});
