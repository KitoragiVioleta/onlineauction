const apiUrl = "/api/onlineauction";
const form = document.querySelector("#bid-form");
const rows = document.querySelector("#bid-rows");
const message = document.querySelector("#message");
const formHeading = document.querySelector("#form-heading");
const submitButton = document.querySelector("#submit-button");
const cancelEditButton = document.querySelector("#cancel-edit");
let editingBidId = null;

function showMessage(text, successful) {
    message.textContent = text;
    message.className = `message ${successful ? "success" : "error"}`;
}

function clearMessage() {
    message.textContent = "";
    message.className = "message";
}

function addCell(row, value) {
    const cell = document.createElement("td");
    cell.textContent = value;
    row.append(cell);
}

function renderBids(bids) {
    rows.replaceChildren();
    if (bids.length === 0) {
        const row = document.createElement("tr");
        const cell = document.createElement("td");
        cell.colSpan = 6;
        cell.textContent = "Ставок ще немає";
        row.append(cell);
        rows.append(row);
        return;
    }

    for (const bid of bids) {
        const row = document.createElement("tr");
        row.dataset.bidId = bid.bidId;
        addCell(row, bid.bidId);
        addCell(row, bid.amount);
        addCell(row, bid.submittedAt);
        addCell(row, bid.bidderId);
        addCell(row, bid.bidderName);

        const actions = document.createElement("td");
        const editButton = document.createElement("button");
        editButton.className = "button";
        editButton.type = "button";
        editButton.dataset.action = "edit";
        editButton.textContent = "Змінити";
        const deleteButton = document.createElement("button");
        deleteButton.className = "button delete";
        deleteButton.type = "button";
        deleteButton.dataset.action = "delete";
        deleteButton.textContent = "Видалити";
        actions.append(editButton, deleteButton);
        row.append(actions);
        rows.append(row);
    }
}

async function loadBids() {
    const response = await fetch(apiUrl);
    const bids = await response.json();
    if (!response.ok) {
        showMessage(bids.message, false);
        return;
    }
    renderBids(bids);
}

function resetForm() {
    form.reset();
    editingBidId = null;
    formHeading.textContent = "Додати ставку";
    submitButton.textContent = "Додати ставку";
    cancelEditButton.hidden = true;
    form.elements.bidId.disabled = false;
}

async function submitBid(event) {
    event.preventDefault();
    const payload = {
        amount: Number(form.elements.amount.value),
        bidderId: form.elements.bidderId.value,
        bidderName: form.elements.bidderName.value
    };
    let url = apiUrl;
    let method = "POST";
    if (editingBidId === null) {
        payload.bidId = form.elements.bidId.value;
    } else {
        url += `/${encodeURIComponent(editingBidId)}`;
        method = "PUT";
    }

    const response = await fetch(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    });
    const result = await response.json();
    showMessage(result.message, response.ok);
    if (response.ok) {
        resetForm();
        await loadBids();
    }
}

async function handleTableAction(event) {
    const button = event.target.closest("button[data-action]");
    if (!button) {
        return;
    }
    const row = button.closest("tr");
    const bidId = row.dataset.bidId;
    if (button.dataset.action === "edit") {
        const cells = row.querySelectorAll("td");
        form.elements.bidId.value = cells[0].textContent;
        form.elements.bidId.disabled = true;
        form.elements.amount.value = cells[1].textContent;
        form.elements.bidderId.value = cells[3].textContent;
        form.elements.bidderName.value = cells[4].textContent;
        editingBidId = bidId;
        formHeading.textContent = "Виправити ставку";
        submitButton.textContent = "Зберегти зміни";
        cancelEditButton.hidden = false;
        clearMessage();
        form.elements.amount.focus();
        return;
    }

    const response = await fetch(`${apiUrl}/${encodeURIComponent(bidId)}`, { method: "DELETE" });
    const result = await response.json();
    showMessage(result.message, response.ok);
    if (response.ok) {
        await loadBids();
    }
}

form.addEventListener("submit", submitBid);
rows.addEventListener("click", handleTableAction);
cancelEditButton.addEventListener("click", resetForm);
loadBids();
