import type { MetadataRoute } from "next";

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        // Block automated AI scrapers, LLM code crawlers, and reverse-engineering agents
        userAgent: [
          "GPTBot",
          "ChatGPT-User",
          "ClaudeBot",
          "anthropic-ai",
          "CCBot",
          "Bytespider",
          "Diffbot",
          "FacebookBot",
          "Google-Extended",
          "Omgilibot",
          "PerplexityBot",
        ],
        disallow: ["/"],
      },
      {
        // Standard search engines allowed for public SEO landing page, but blocked from internal paths
        userAgent: "*",
        allow: "/",
        disallow: ["/api/", "/_next/", "/dashboard", "/login"],
      },
    ],
  };
}
