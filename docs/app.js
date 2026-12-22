(() => {
  const REPO = "yuelangmanle/ww.folio";
  const GITHUB_RELEASES_API = `https://api.github.com/repos/${REPO}/releases?per_page=8`;
  const FALLBACK_JSON_URL = "./releases-fallback.json";

  // 1. Mobile Navigation Drawer Toggle
  const menuToggle = document.getElementById("mobile-menu-toggle");
  const mobileDrawer = document.getElementById("mobile-drawer");
  if (menuToggle && mobileDrawer) {
    menuToggle.addEventListener("click", () => {
      const expanded = menuToggle.getAttribute("aria-expanded") === "true";
      menuToggle.setAttribute("aria-expanded", String(!expanded));
      mobileDrawer.hidden = expanded;
    });
    mobileDrawer.querySelectorAll("a").forEach((link) => {
      link.addEventListener("click", () => {
        menuToggle.setAttribute("aria-expanded", "false");
        mobileDrawer.hidden = true;
      });
    });
  }

  // 2. Smooth Scroll Reveal Choreography
  const revealNodes = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add("is-visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.12, rootMargin: "0px 0px -30px 0px" }
    );
    revealNodes.forEach((el) => observer.observe(el));
  } else {
    revealNodes.forEach((el) => el.classList.add("is-visible"));
  }

  // 3. Formatting Helpers
  function formatFileSize(bytes) {
    if (!bytes || bytes <= 0) return "";
    const mb = bytes / (1024 * 1024);
    return `${mb.toFixed(1)} MB`;
  }

  function formatDate(isoString) {
    if (!isoString) return "";
    const d = new Date(isoString);
    if (Number.isNaN(d.getTime())) return "";
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, "0");
    const day = String(d.getDate()).padStart(2, "0");
    return `${y}-${m}-${day}`;
  }

  function findApkAsset(release) {
    if (!release || !Array.isArray(release.assets)) return null;
    return release.assets.find(
      (a) => typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk")
    ) || null;
  }

  function findShaAsset(release) {
    if (!release || !Array.isArray(release.assets)) return null;
    return release.assets.find(
      (a) => typeof a.name === "string" && a.name.toUpperCase().includes("SHA256")
    ) || null;
  }

  // Safe DOM-based Markdown renderer for GitHub Release Notes (never uses innerHTML on untrusted text)
  function renderReleaseBodySafe(markdownText) {
    const container = document.createElement("div");
    container.className = "release-notes";
    const lines = String(markdownText || "").split(/\r?\n/);
    let currentList = null;

    const flushList = () => {
      if (currentList) {
        container.appendChild(currentList);
        currentList = null;
      }
    };

    lines.forEach((rawLine) => {
      const line = rawLine.trim();
      if (!line || line === "---") {
        flushList();
        return;
      }
      if (line.startsWith("### ") || line.startsWith("## ")) {
        flushList();
        const heading = document.createElement("h4");
        heading.textContent = line.replace(/^#{2,3}\s+/, "");
        container.appendChild(heading);
        return;
      }
      if (line.startsWith("- ") || line.startsWith("* ")) {
        if (!currentList) {
          currentList = document.createElement("ul");
        }
        const li = document.createElement("li");
        li.textContent = line.slice(2).replace(/\*\*(.*?)\*\*/g, "$1");
        currentList.appendChild(li);
        return;
      }
      flushList();
      const p = document.createElement("p");
      p.textContent = line.replace(/\*\*(.*?)\*\*/g, "$1");
      container.appendChild(p);
    });

    flushList();
    return container;
  }

  function updateDownloadCtas(latestRelease) {
    if (!latestRelease) return;
    const tag = latestRelease.tag_name || "v6.2.0";
    const apk = findApkAsset(latestRelease);
    const sha = findShaAsset(latestRelease);
    const downloadUrl = (apk && apk.browser_download_url) || latestRelease.html_url || `https://github.com/${REPO}/releases/latest`;
    const sizeText = apk ? formatFileSize(apk.size) : "";
    const dateText = formatDate(latestRelease.published_at);

    const navBadge = document.getElementById("nav-version-badge");
    const navBtn = document.getElementById("nav-download-btn");
    const heroPill = document.getElementById("hero-release-label");
    const heroBtn = document.getElementById("hero-download-btn");
    const heroBtnText = document.getElementById("hero-download-text");
    const footerBtn = document.getElementById("footer-download-btn");
    const footerBtnText = document.getElementById("footer-download-text");
    const metaSize = document.getElementById("meta-size");
    const metaDate = document.getElementById("meta-date");
    const metaSha = document.getElementById("meta-sha-link");

    if (navBadge) navBadge.textContent = tag;
    if (navBtn) navBtn.href = downloadUrl;
    if (heroPill) heroPill.textContent = `最新正式版 ${tag} · GitHub Releases 自动构建`;
    if (heroBtn) heroBtn.href = downloadUrl;
    if (heroBtnText) heroBtnText.textContent = `下载最新版 APK (${tag})`;
    if (footerBtn) footerBtn.href = downloadUrl;
    if (footerBtnText) footerBtnText.textContent = `立即免费下载 ${tag} APK`;
    if (metaSize) metaSize.textContent = sizeText ? `安装包 ${sizeText}` : "APK 自动直连 GitHub Releases";
    if (metaDate) metaDate.textContent = dateText ? `发布于 ${dateText}` : "Android 8.0+ 全适配";
    if (metaSha) {
      metaSha.href = (sha && sha.browser_download_url) || latestRelease.html_url || `https://github.com/${REPO}/releases/latest`;
    }
  }

  function renderChangelog(releases, sourceLabel) {
    const listEl = document.getElementById("changelog-list");
    const statusEl = document.getElementById("changelog-sync-status");
    if (!listEl) return;
    listEl.replaceChildren();

    const valid = (Array.isArray(releases) ? releases : []).filter((r) => !r.draft).slice(0, 6);
    if (valid.length === 0) return;

    updateDownloadCtas(valid[0]);

    if (statusEl && sourceLabel) {
      statusEl.textContent = sourceLabel;
    }

    valid.forEach((rel, index) => {
      const card = document.createElement("article");
      card.className = index === 0 ? "release-card is-latest" : "release-card";

      const head = document.createElement("div");
      head.className = "release-card-head";

      const titleGroup = document.createElement("div");
      titleGroup.className = "release-title-group";

      const tagSpan = document.createElement("span");
      tagSpan.className = "release-tag";
      tagSpan.textContent = index === 0 ? `${rel.tag_name} · 最新` : rel.tag_name;

      const nameEl = document.createElement("h3");
      nameEl.className = "release-name";
      nameEl.textContent = rel.name || `文文拾光 ${rel.tag_name}`;

      const dateEl = document.createElement("span");
      dateEl.className = "release-date";
      dateEl.textContent = formatDate(rel.published_at);

      titleGroup.append(tagSpan, nameEl, dateEl);

      const actions = document.createElement("div");
      actions.className = "release-actions";

      const apk = findApkAsset(rel);
      const dlLink = document.createElement("a");
      dlLink.className = "release-apk-btn";
      dlLink.href = (apk && apk.browser_download_url) || rel.html_url || `https://github.com/${REPO}/releases`;
      dlLink.target = "_blank";
      dlLink.rel = "noopener noreferrer";
      const sizeStr = apk ? ` · ${formatFileSize(apk.size)}` : "";
      dlLink.textContent = `下载 APK${sizeStr}`;

      actions.appendChild(dlLink);
      head.append(titleGroup, actions);

      const bodyNode = renderReleaseBodySafe(rel.body || "持续优化性能与使用体验。");
      card.append(head, bodyNode);
      listEl.appendChild(card);
    });
  }

  async function hydrateFromGitHub() {
    // Instant first paint from bundled fallback JSON synced during GitHub Pages deploy
    try {
      const fallbackResp = await fetch(FALLBACK_JSON_URL, { cache: "no-cache" });
      if (fallbackResp.ok) {
        const fallbackData = await fallbackResp.json();
        renderChangelog(fallbackData, "已加载最新发行版日志，正在连接 GitHub Releases 核验更新…");
      }
    } catch (_) {
      // Ignore fallback fetch error
    }

    // Live refresh directly from GitHub Releases API
    try {
      const liveResp = await fetch(GITHUB_RELEASES_API, {
        headers: { Accept: "application/vnd.github+json" }
      });
      if (liveResp.ok) {
        const liveReleases = await liveResp.json();
        if (Array.isArray(liveReleases) && liveReleases.length > 0) {
          renderChangelog(
            liveReleases,
            `已实时同步 GitHub Releases（当前最新 ${liveReleases[0].tag_name}），每次推版自动更新下载与日志。`
          );
        }
      }
    } catch (_) {
      const statusEl = document.getElementById("changelog-sync-status");
      if (statusEl) {
        statusEl.textContent = "已展示随 GitHub Pages 同步的最新发行版信息（离线/限流兜底模式）。";
      }
    }
  }

  hydrateFromGitHub();
})();
