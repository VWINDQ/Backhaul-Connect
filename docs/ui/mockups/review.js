(() => {
  const pages = new Set(["dashboard", "request", "matches", "route", "tracking"]);
  const local = location.protocol === "file:";
  const entry = new URL(location.href);
  const content = document.querySelector("#page-content");
  const header = document.querySelector("#review-page");
  const slugOf = (url) => url.pathname.split("/").pop().replace(/\.html$/, "");
  let active = slugOf(entry);
  let pending;

  function commit(nextContent, slug, title, label) {
    content.replaceChildren(...nextContent.childNodes);
    active = slug;
    document.title = title;
    header.textContent = label;
    document.querySelectorAll("aside nav a, .flow a").forEach((link) => {
      const selected = slugOf(new URL(link.href)) === slug;
      link.classList.toggle(link.closest(".flow") ? "current" : "active", selected);
      if (selected) link.setAttribute("aria-current", "page");
      else link.removeAttribute("aria-current");
    });
  }

  async function show(url, push) {
    pending?.abort();
    const slug = local ? url.hash.slice(1) || slugOf(entry) : slugOf(url);
    if (!pages.has(slug) || slug === active) return;
    const controller = new AbortController();
    pending = controller;
    try {
      if (local) {
        const template = document.getElementById("local-" + slug);
        if (push) history.pushState(null, "", url);
        commit(template.content.cloneNode(true), slug,
          template.dataset.title + " · Backhaul Connect Design Review",
          "Design review · " + template.dataset.pg);
      } else {
        const response = await fetch(url, { signal: controller.signal });
        if (!response.ok) throw new Error("Preview unavailable");
        const page = new DOMParser().parseFromString(await response.text(), "text/html");
        const incoming = page.querySelector("#page-content");
        const label = page.querySelector("#review-page");
        if (!incoming || !label) throw new Error("Incomplete preview page");
        if (controller.signal.aborted) return;
        if (push) history.pushState(null, "", url);
        commit(incoming, slug, page.title, label.textContent);
      }
    } catch {
      if (!controller.signal.aborted && !local) {
        if (push) location.assign(url.href);
        else location.replace(url.href);
      }
    }
  }

  document.addEventListener("click", (event) => {
    const link = event.target.closest("a");
    if (!link || event.defaultPrevented || event.button !== 0 ||
        event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
    const href = link.getAttribute("href");
    const slug = href?.match(/^([a-z]+)\.html$/)?.[1];
    if (!pages.has(slug)) return;
    event.preventDefault();
    const url = local ? new URL("#" + slug, entry) : new URL(link.href);
    show(url, true);
  });
  window.addEventListener("popstate", () => show(new URL(location.href), false));
  if (local) show(entry, false);
})();

(() => {
  document.addEventListener("change", (event) => {
    const select = event.target.closest("[data-province]");
    if (!select) return;
    const key = select.closest("[data-location]").dataset.location;
    const label = document.querySelector(`[data-province-summary="${key}"]`);
    if (label) label.textContent = select.value === "กรุงเทพมหานคร" ? "กรุงเทพฯ" : select.value;
  });

  document.addEventListener("click", (event) => {
    const trigger = event.target.closest("[data-open-map]");
    if (!trigger) return;
    const dialog = trigger.closest("main").querySelector(".location-dialog");
    const fieldset = trigger.closest("[data-location]");
    const latitude = fieldset.querySelector("[data-latitude]");
    const longitude = fieldset.querySelector("[data-longitude]");
    const status = dialog.querySelector("[data-map-status]");
    const confirm = dialog.querySelector("[data-confirm-map]");
    const cancel = dialog.querySelector("[data-close-map]");
    let point;
    let map;
    confirm.disabled = true;
    status.textContent = "";
    dialog.showModal();
    const mapSurface = dialog.querySelector(".location-map");
    mapSurface.hidden = true;
    if (location.protocol === "file:") {
      const preview = document.createElement("a");
      preview.href = "http://127.0.0.1:8765/request.html";
      preview.className = "textlink";
      preview.textContent = "เปิดหน้าคำร้องผ่าน localhost";
      status.append("แผนที่ไม่รองรับการเปิดแบบไฟล์โดยตรง ", preview,
        " หรือกรอกพิกัดในช่องเดิมได้");
    } else if (window.L) {
      mapSurface.hidden = false;
      const parsed = [latitude.valueAsNumber, longitude.valueAsNumber];
      const hasPoint = parsed.every(Number.isFinite) &&
        Math.abs(parsed[0]) <= 90 && Math.abs(parsed[1]) <= 180;
      const center = hasPoint ? parsed : [13.7, 101];
      map = L.map(mapSurface).setView(center, hasPoint ? 12 : 6);
      const tiles = L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        referrerPolicy: "strict-origin-when-cross-origin",
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
      }).addTo(map);
      let tileLoaded = false;
      tiles.on("tileload", () => { tileLoaded = true; });
      tiles.on("tileerror", ({ tile }) => { tile.style.visibility = "hidden"; });
      tiles.on("load", () => {
        if (!tileLoaded) {
          mapSurface.hidden = true;
          confirm.disabled = true;
          status.textContent = "โหลดภาพแผนที่ไม่สำเร็จ กรุณากรอกพิกัดในช่องละติจูดและลองจิจูด";
        }
      });
      const marker = L.circleMarker(center, { radius: 7, color: "#302400", fillColor: "#ffcf24", fillOpacity: 1 });
      if (hasPoint) marker.addTo(map);
      map.on("click", (selection) => {
        point = selection.latlng.wrap();
        marker.setLatLng(point).addTo(map);
        status.textContent = `${point.lat.toFixed(6)}, ${point.lng.toFixed(6)}`;
        confirm.disabled = false;
      });
    } else {
      status.textContent = "เปิดแผนที่ไม่ได้ คุณยังกรอกพิกัดในช่องโดยตรงได้";
    }

    cancel.onclick = () => dialog.close();
    confirm.onclick = () => {
      if (!point) return;
      latitude.value = point.lat.toFixed(6);
      longitude.value = point.lng.toFixed(6);
      dialog.close();
    };
    dialog.addEventListener("close", () => {
      map?.remove();
      trigger.focus();
    }, { once: true });
  });
})();
