/**
 * ApiClient — talks to the PackWise server (ApiController) over HTTP/JSON.
 * One method per server endpoint; it never touches the page (that is PackWiseGUI's job).
 */
export class ApiClient {
  getCatalog() {
    return this.#request("/api/catalog");
  }

  getState() {
    return this.#request("/api/state");
  }

  createTrip(req) {
    return this.#request("/api/trip", "POST", req);
  }

  addItem(req) {
    return this.#request("/api/items", "POST", req);
  }

  updateItem(itemId, req) {
    return this.#request(`/api/items/${encodeURIComponent(itemId)}`, "PUT", req);
  }

  deleteItem(itemId) {
    return this.#request(`/api/items/${encodeURIComponent(itemId)}`, "DELETE");
  }

  moveItem(itemId, req) {
    return this.#request(`/api/items/${encodeURIComponent(itemId)}/move`, "POST", req);
  }

  addLuggage(req) {
    return this.#request("/api/luggage", "POST", req);
  }

  deleteLuggage(bagId) {
    return this.#request(`/api/luggage/${encodeURIComponent(bagId)}`, "DELETE");
  }

  async #request(path, method = "GET", body = null) {
    const options = { method, headers: {} };
    if (body !== null) {
      options.headers["Content-Type"] = "application/json";
      options.body = JSON.stringify(body);
    }
    const res = await fetch(path, options);
    let data = null;
    try {
      data = await res.json();
    } catch {
      // Non-JSON body (e.g. server crash page); handled below.
    }
    if (!res.ok) {
      throw new Error((data && data.error) || `Request failed (${res.status})`);
    }
    return data;
  }
}
