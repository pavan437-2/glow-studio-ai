import {
  useEffect,
  useRef,
  useState,
} from "react";

import type { SubmitEvent } from "react";

import axios from "axios";

import { Link } from "react-router-dom";

import {
  Bot,
  User,
  Send,
  CalendarPlus,
  CalendarX,
  CalendarClock,
  ShieldCheck,
  RotateCcw,
  LoaderCircle,
  AlertCircle,
  CheckCircle2,
  Copy,
  KeyRound,
  X,
} from "lucide-react";

import {
  sendChatMessage,
  confirmChatAction,
  rejectChatAction,
  getChatActionStatus,
  verifyChatAppointment,
  recoverChatCredentials,
} from "../services/chatService";

import type {
  ChatMessage,
  PendingActionResponse,
  ConfirmActionResponse,
  VerifiedAppointmentResponse,
  AppointmentCredentials,
} from "../types/chat";

import {
  formatAppointmentDate,
  formatAppointmentTime,
  formatPrice,
} from "../utils/dateTime";

import "./ChatPage.css";

const WELCOME_MESSAGE: ChatMessage = {
  id: "welcome",
  role: "assistant",
  content:
    "Hi! Welcome to Glow Studio. I can help you check services, book appointments, cancel or reschedule existing bookings. You can chat with me in English or Hinglish.",
  timestamp: "",
};

const TOKEN_PATTERN = /^[A-Za-z0-9_-]{43}$/;

function createMessage(
  role: ChatMessage["role"],
  content: string,
): ChatMessage {
  return {
    id: crypto.randomUUID(),
    role,
    content,
    timestamp: new Date().toISOString(),
  };
}

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const status = error.response?.status;

    const data = error.response?.data;

    if (status === 429) {
      return "The AI assistant is receiving too many requests. Please try again shortly.";
    }

    if (status === 410) {
      return "Your session has expired. Please start a new conversation.";
    }

    if (status === 403) {
      return "Appointment verification is required or has expired.";
    }

    if (status === 404) {
      return "The requested session or appointment could not be found. Check your credentials.";
    }

    if (typeof data?.detail === "string") {
      return data.detail;
    }

    if (typeof data?.message === "string") {
      return data.message;
    }

    if (!error.response) {
      return "Unable to connect to the server. Please check your connection.";
    }

    if (status && status >= 500) {
      return "The server is temporarily unavailable.";
    }
  }

  return "Something went wrong. Please try again.";
}

function isUncertainError(error: unknown): boolean {
  if (!axios.isAxiosError(error)) {
    return true;
  }

  return (
    !error.response ||
    error.response.status >= 500
  );
}

function getActionTitle(
  type: PendingActionResponse["type"],
): string {
  switch (type) {
    case "CREATE_BOOKING":
      return "Review your booking";

    case "CANCEL_BOOKING":
      return "Review cancellation";

    case "RESCHEDULE_BOOKING":
      return "Review rescheduling";
  }
}

function getConfirmLabel(
  type: PendingActionResponse["type"],
): string {
  switch (type) {
    case "CREATE_BOOKING":
      return "Confirm booking";

    case "CANCEL_BOOKING":
      return "Confirm cancellation";

    case "RESCHEDULE_BOOKING":
      return "Confirm rescheduling";
  }
}

export default function ChatPage() {
  const [messages, setMessages] = useState<ChatMessage[]>([
    WELCOME_MESSAGE,
  ]);

  const [message, setMessage] = useState("");

  const [sessionId, setSessionId] =
    useState<string | null>(null);

  const [sessionExpiresAt, setSessionExpiresAt] =
    useState<string | null>(null);

  const [pendingAction, setPendingAction] =
    useState<PendingActionResponse | null>(null);

  const [actionResult, setActionResult] =
    useState<ConfirmActionResponse | null>(null);

  const [verification, setVerification] =
    useState<VerifiedAppointmentResponse | null>(null);

  const [credentials, setCredentials] =
    useState<AppointmentCredentials | null>(null);

  const [showVerification, setShowVerification] =
    useState(false);

  const [appointmentId, setAppointmentId] =
    useState("");

  const [managementToken, setManagementToken] =
    useState("");

  const [busy, setBusy] = useState(false);

  const [uncertain, setUncertain] = useState(false);

  const [chatBlocked, setChatBlocked] = useState(false);

  const [error, setError] = useState("");

  const [notice, setNotice] = useState("");

  const [currentTime, setCurrentTime] =
    useState(() => Date.now());

  const actionLock = useRef(false);

  const bottomRef = useRef<HTMLDivElement>(null);

  // Update expiration countdowns.

  useEffect(() => {
    const timer = window.setInterval(() => {
      setCurrentTime(Date.now());
    }, 1000);

    return () => window.clearInterval(timer);
  }, []);

  // Scroll to the latest conversation content.

  useEffect(() => {
    bottomRef.current?.scrollIntoView({
      behavior: "smooth",
    });
  }, [
    messages,
    pendingAction,
    actionResult,
    busy,
    credentials,
  ]);

  const sessionExpired =
    sessionExpiresAt !== null &&
    new Date(sessionExpiresAt).getTime() <= currentTime;

  const verificationActive =
    verification !== null &&
    new Date(verification.expiresAt).getTime() >
      currentTime &&
    !sessionExpired;

  const remainingSeconds = pendingAction
    ? Math.max(
        0,
        Math.ceil(
          (
            new Date(pendingAction.expiresAt).getTime() -
            currentTime
          ) / 1000,
        ),
      )
    : 0;

  const actionExpired =
    pendingAction !== null &&
    remainingSeconds === 0;

  const actionUnresolved =
    pendingAction !== null &&
    (
      pendingAction.status === "PROCESSING" ||
      pendingAction.status === "UNKNOWN" ||
      (
        pendingAction.status === "PENDING" &&
        !actionExpired
      )
    );

  const chatDisabled =
    busy ||
    uncertain ||
    chatBlocked ||
    actionUnresolved ||
    sessionExpired;

  function beginOperation(): boolean {
    if (actionLock.current) {
      return false;
    }

    actionLock.current = true;

    setBusy(true);
    setError("");
    setNotice("");

    return true;
  }

  function finishOperation() {
    actionLock.current = false;
    setBusy(false);
  }

  function appendAssistantMessage(content: string) {
    setMessages((previous) => [
      ...previous,
      createMessage("assistant", content),
    ]);
  }

  // Send a normal conversation message.

  async function sendMessage(value: string) {
    const text = value.trim();

    if (!text || chatDisabled) {
      return;
    }

    if (text.length > 1000) {
      setError(
        "Please keep your message under 1000 characters.",
      );

      return;
    }

    // Basic protection against accidentally pasting
    // management tokens or session credentials.

    if (/[A-Za-z0-9_-]{43,}/.test(text)) {
      setError(
        "Please do not enter appointment tokens or access credentials in the chat. Use the secure verification form.",
      );

      return;
    }

    if (!beginOperation()) {
      return;
    }

    setMessage("");

    setMessages((previous) => [
      ...previous,
      createMessage("user", text),
    ]);

    try {
      const response = await sendChatMessage({
        ...(sessionId ? { sessionId } : {}),
        message: text,
      });

      setSessionId(response.sessionId);

      setSessionExpiresAt(response.expiresAt);

      appendAssistantMessage(response.reply);

      setPendingAction(response.pendingAction);

      if (response.pendingAction?.status === "PENDING") {
        setActionResult(null);
      }
    } catch (requestError) {
      setError(getErrorMessage(requestError));

      // A lost response could mean the backend saved
      // a pending action that the frontend never received.

      if (
        isUncertainError(requestError) ||
        (
          axios.isAxiosError(requestError) &&
          requestError.response?.status === 409
        )
      ) {
        setChatBlocked(true);

        setError(
          "The conversation state could not be verified. Start a new chat before continuing. No appointment is confirmed by a chat message alone.",
        );
      } else {
        setMessage(text);
      }
    } finally {
      finishOperation();
    }
  }

  function handleSubmit(
    event: SubmitEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    void sendMessage(message);
  }

  // Open secure appointment verification.

  function openVerification() {
    if (
      busy ||
      uncertain ||
      actionUnresolved ||
      chatBlocked ||
      sessionExpired
    ) {
      return;
    }

    setError("");
    setShowVerification(true);
  }

  async function handleVerification(
    event: SubmitEvent<HTMLFormElement>,
  ) {
    event.preventDefault();

    if (
      actionUnresolved ||
      uncertain ||
      sessionExpired ||
      chatBlocked
    ) {
      return;
    }

    const id = appointmentId.trim();

    const token = managementToken.trim();

    if (!id || id.length > 100) {
      setError("Enter a valid appointment ID.");
      return;
    }

    if (!TOKEN_PATTERN.test(token)) {
      setError("Enter a valid management token.");
      return;
    }

    if (!beginOperation()) {
      return;
    }

    try {
      let activeSessionId = sessionId;

      // The verification endpoint requires
      // an existing chat session.

      if (!activeSessionId) {
        const initialResponse = await sendChatMessage({
          message:
            "I want to manage an existing appointment.",
        });

        activeSessionId = initialResponse.sessionId;

        setSessionId(activeSessionId);

        setSessionExpiresAt(
          initialResponse.expiresAt,
        );

        setPendingAction(
          initialResponse.pendingAction,
        );

        appendAssistantMessage(
          initialResponse.reply,
        );

        if (
          initialResponse.pendingAction?.status ===
          "PENDING"
        ) {
          setError(
            "Resolve the prepared action before verification.",
          );

          return;
        }
      }

      const response = await verifyChatAppointment({
        sessionId: activeSessionId,
        appointmentId: id,
        managementToken: token,
      });

      setVerification(response);

      setShowVerification(false);

      setAppointmentId("");

      appendAssistantMessage(
        "Your appointment has been verified. You can now ask me to cancel or reschedule it.",
      );
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      // Never retain the entered token unnecessarily.

      setManagementToken("");

      finishOperation();
    }
  }

  // Apply a server-confirmed action result.

  function applyActionResult(
    result: ConfirmActionResponse,
  ) {
    setActionResult(result);

    setPendingAction((previous) =>
      previous
        ? {
            ...previous,
            status: result.status,
          }
        : null,
    );

    const unresolved =
      result.status === "PROCESSING" ||
      result.status === "UNKNOWN";

    setUncertain(unresolved);

    if (result.booking?.managementToken) {
      setCredentials({
        appointmentId:
          result.booking.appointmentId,
        managementToken:
          result.booking.managementToken,
      });
    }

    if (result.appointment) {
      const updatedAppointment = result.appointment;

      setVerification((previous) =>
        previous &&
        previous.appointment.appointmentId ===
          updatedAppointment.appointmentId
          ? {
              ...previous,
              appointment: updatedAppointment,
            }
          : previous,
      );
    }

    if (
      result.status !== "PROCESSING" &&
      result.status !== "UNKNOWN"
    ) {
      appendAssistantMessage(result.message);
    }
  }

  // Confirm, reject or check an action.

  async function handleAction(
    operation: "confirm" | "reject" | "status",
  ) {
    if (!sessionId || !pendingAction) {
      return;
    }

    if (sessionExpired) {
      setError(
        "Your session has expired. Use Manage Booking to check your appointment.",
      );

      return;
    }

    if (
      operation === "confirm" &&
      (
        uncertain ||
        actionExpired ||
        pendingAction.status !== "PENDING"
      )
    ) {
      return;
    }

    if (
      operation === "reject" &&
      (
        uncertain ||
        pendingAction.status !== "PENDING"
      )
    ) {
      return;
    }

    if (!beginOperation()) {
      return;
    }

    const request = {
      sessionId,
      actionId: pendingAction.actionId,
    };

    try {
      let result: ConfirmActionResponse;

      switch (operation) {
        case "confirm":
          result = await confirmChatAction(request);
          break;

        case "reject":
          result = await rejectChatAction(request);
          break;

        case "status":
          result = await getChatActionStatus(request);
          break;
      }

      applyActionResult(result);
    } catch (requestError) {
      setError(getErrorMessage(requestError));

      // Do not blindly retry a mutation
      // when the server outcome is unknown.

      if (
        operation !== "status" ||
        isUncertainError(requestError)
      ) {
        setUncertain(true);

        setError(
          "The action outcome could not be verified. Use Check action status before continuing.",
        );
      }
    } finally {
      finishOperation();
    }
  }

  // Recover credentials for a successful AI booking.

  async function handleCredentialRecovery() {
    if (
      !sessionId ||
      !pendingAction ||
      pendingAction.type !== "CREATE_BOOKING" ||
      pendingAction.status !== "CONFIRMED" ||
      sessionExpired
    ) {
      return;
    }

    const accepted = window.confirm(
      "Recovering credentials creates a new management token and invalidates the previous token. Continue?",
    );

    if (!accepted || !beginOperation()) {
      return;
    }

    // The previous token might be invalidated
    // even if the network response is lost.

    setCredentials(null);

    try {
      const response = await recoverChatCredentials({
        sessionId,
        actionId: pendingAction.actionId,
      });

      setCredentials({
        appointmentId: response.appointmentId,
        managementToken: response.managementToken,
      });

      setNotice(response.message);
    } catch (requestError) {
      setError(
        `${getErrorMessage(requestError)} The previous token may no longer be valid.`,
      );
    } finally {
      finishOperation();
    }
  }

  async function copyText(
    value: string,
    label: string,
  ) {
    try {
      await navigator.clipboard.writeText(value);

      setNotice(`${label} copied successfully.`);
    } catch {
      setError(
        "Unable to copy automatically. Please copy the value manually.",
      );
    }
  }

  function resetChat() {
    if (busy || actionLock.current) {
      return;
    }

    if (
      uncertain ||
      pendingAction?.status === "PROCESSING" ||
      pendingAction?.status === "UNKNOWN"
    ) {
      setError(
        "Check the current action status before starting a new conversation.",
      );

      return;
    }

    if (credentials || actionUnresolved) {
      const accepted = window.confirm(
        "Starting a new chat clears your current conversation and credentials from this page. Save any appointment credentials first. Continue?",
      );

      if (!accepted) {
        return;
      }
    }

    setMessages([WELCOME_MESSAGE]);

    setMessage("");
    setSessionId(null);
    setSessionExpiresAt(null);
    setPendingAction(null);
    setActionResult(null);
    setVerification(null);
    setCredentials(null);
    setAppointmentId("");
    setManagementToken("");
    setShowVerification(false);
    setUncertain(false);
    setChatBlocked(false);
    setError("");
    setNotice("");
  }

  return (
    <main className="glow-chat-page">
      <section className="glow-chat-intro">
        <span className="glow-chat-eyebrow">
          YOUR PERSONAL SALON ASSISTANT
        </span>

        <h1>How can we help you today?</h1>

        <p>
          Book your next appointment or manage an existing
          booking through a simple conversation.
        </p>
      </section>

      <section className="glow-chat-shell">
        <header className="glow-chat-header">
          <div className="glow-chat-avatar">
            <Bot size={26} />
          </div>

          <div className="glow-chat-header-info">
            <h2>Glow Studio Assistant</h2>

            <p>AI-powered appointment assistance</p>
          </div>

          <button
            type="button"
            className="glow-chat-icon-button"
            title="Start a new chat"
            aria-label="Start a new chat"
            onClick={resetChat}
            disabled={busy}
          >
            <RotateCcw size={20} />
          </button>
        </header>

        {verificationActive && verification && (
          <div className="glow-chat-verified">
            <ShieldCheck size={20} />

            <div>
              <strong>Appointment verified</strong>

              <span>
                {verification.appointment.serviceName}
                {" · "}
                {verification.appointment.stylistName}
                {" · "}
                {verification.appointment.status}
              </span>
            </div>
          </div>
        )}

        {verification && !verificationActive && (
          <div className="glow-chat-warning">
            <AlertCircle size={18} />

            Appointment verification has expired.
            Please verify again before making changes.
          </div>
        )}

        <div
          className="glow-chat-messages"
          role="log"
          aria-label="Chat conversation"
          aria-live="polite"
        >
          {messages.map((item) => (
            <div
              key={item.id}
              className={`glow-chat-message-row ${item.role}`}
            >
              <div className="glow-chat-message-avatar">
                {item.role === "assistant" ? (
                  <Bot size={19} />
                ) : (
                  <User size={19} />
                )}
              </div>

              <div className="glow-chat-bubble">
                {item.content}
              </div>
            </div>
          ))}

          {pendingAction && (
            <section className="glow-chat-action-card">
              <div className="glow-chat-card-heading">
                {pendingAction.type ===
                "CANCEL_BOOKING" ? (
                  <CalendarX size={23} />
                ) : pendingAction.type ===
                  "RESCHEDULE_BOOKING" ? (
                  <CalendarClock size={23} />
                ) : (
                  <CalendarPlus size={23} />
                )}

                <h3>
                  {getActionTitle(pendingAction.type)}
                </h3>
              </div>

              <div className="glow-chat-action-summary">
                {pendingAction.summary}
              </div>

              <div className="glow-chat-action-status">
                Status:{" "}
                <strong>
                  {pendingAction.status === "PENDING" &&
                  actionExpired &&
                  !uncertain
                    ? "EXPIRED"
                    : pendingAction.status}
                </strong>
              </div>

              {pendingAction.status === "PENDING" &&
                !actionExpired &&
                !uncertain && (
                  <>
                    <p className="glow-chat-countdown">
                      Confirm within{" "}
                      {Math.floor(remainingSeconds / 60)}
                      :
                      {String(
                        remainingSeconds % 60,
                      ).padStart(2, "0")}
                    </p>

                    <div className="glow-chat-action-buttons">
                      <button
                        type="button"
                        className="glow-chat-secondary"
                        disabled={busy || sessionExpired}
                        onClick={() =>
                          void handleAction("reject")
                        }
                      >
                        Reject
                      </button>

                      <button
                        type="button"
                        className={
                          pendingAction.type ===
                          "CANCEL_BOOKING"
                            ? "glow-chat-danger"
                            : "glow-chat-primary"
                        }
                        disabled={busy || sessionExpired}
                        onClick={() =>
                          void handleAction("confirm")
                        }
                      >
                        {getConfirmLabel(
                          pendingAction.type,
                        )}
                      </button>
                    </div>
                  </>
                )}

              {(uncertain ||
                pendingAction.status === "PROCESSING" ||
                pendingAction.status === "UNKNOWN") && (
                <div className="glow-chat-recovery">
                  <p>
                    The operation outcome needs verification.
                    Do not submit another confirmation.
                  </p>

                  <button
                    type="button"
                    className="glow-chat-secondary"
                    disabled={busy || sessionExpired}
                    onClick={() =>
                      void handleAction("status")
                    }
                  >
                    Check action status
                  </button>
                </div>
              )}

              {pendingAction.status === "PENDING" &&
                actionExpired &&
                !uncertain && (
                  <p className="glow-chat-muted">
                    This confirmation has expired.
                    Request a new appointment action.
                  </p>
                )}
            </section>
          )}

          {actionResult &&
            actionResult.status === "CONFIRMED" && (
              <section className="glow-chat-success-card">
                <div className="glow-chat-card-heading">
                  <CheckCircle2 size={24} />

                  <h3>Operation successful</h3>
                </div>

                <p>{actionResult.message}</p>

                {(actionResult.appointment ||
                  actionResult.booking) && (
                  <div className="glow-chat-result-details">
                    <strong>
                      {actionResult.appointment
                        ?.serviceName ??
                        actionResult.booking?.serviceName}
                    </strong>

                    <span>
                      Stylist:{" "}
                      {actionResult.appointment
                        ?.stylistName ??
                        actionResult.booking?.stylistName}
                    </span>

                    <span>
                      {formatAppointmentDate(
                        actionResult.appointment
                          ?.startTime ??
                          actionResult.booking!.startTime,
                      )}
                    </span>

                    <span>
                      {formatAppointmentTime(
                        actionResult.appointment
                          ?.startTime ??
                          actionResult.booking!.startTime,
                      )}
                    </span>

                    <span>
                      {formatPrice(
                        actionResult.appointment?.price ??
                          actionResult.booking!.price,
                      )}
                    </span>
                  </div>
                )}

                {pendingAction?.type ===
                  "CREATE_BOOKING" &&
                  !credentials && (
                    <button
                      type="button"
                      className="glow-chat-secondary"
                      disabled={busy || sessionExpired}
                      onClick={() =>
                        void handleCredentialRecovery()
                      }
                    >
                      <KeyRound size={17} />

                      Recover management credentials
                    </button>
                  )}
              </section>
            )}

          {credentials && (
            <section className="glow-chat-credentials">
              <div className="glow-chat-card-heading">
                <KeyRound size={23} />

                <h3>Save your appointment credentials</h3>
              </div>

              <p>
                Keep these credentials private. You will need
                them to manage your appointment later.
              </p>

              <label>Appointment ID</label>

              <div className="glow-chat-copy-row">
                <code>{credentials.appointmentId}</code>

                <button
                  type="button"
                  aria-label="Copy appointment ID"
                  onClick={() =>
                    void copyText(
                      credentials.appointmentId,
                      "Appointment ID",
                    )
                  }
                >
                  <Copy size={17} />
                </button>
              </div>

              <label>Management token</label>

              <div className="glow-chat-copy-row">
                <code>
                  {credentials.managementToken}
                </code>

                <button
                  type="button"
                  aria-label="Copy management token"
                  onClick={() =>
                    void copyText(
                      credentials.managementToken,
                      "Management token",
                    )
                  }
                >
                  <Copy size={17} />
                </button>
              </div>

              <Link to="/manage-booking">
                Open Manage Booking
              </Link>
            </section>
          )}

          {busy && (
            <div className="glow-chat-loading">
              <LoaderCircle
                size={19}
                className="glow-chat-spinner"
              />

              Processing your request...
            </div>
          )}

          <div ref={bottomRef} />
        </div>

        {showVerification && (
          <form
            className="glow-chat-verification-form"
            onSubmit={handleVerification}
          >
            <div className="glow-chat-card-heading">
              <ShieldCheck size={23} />

              <h3>Verify your appointment</h3>

              <button
                type="button"
                className="glow-chat-icon-button"
                aria-label="Close verification form"
                disabled={busy}
                onClick={() => {
                  setShowVerification(false);
                  setManagementToken("");
                }}
              >
                <X size={19} />
              </button>
            </div>

            <p>
              Your management token is submitted directly
              to our backend, not to the AI model.
            </p>

            <label htmlFor="chat-appointment-id">
              Appointment ID
            </label>

            <input
              id="chat-appointment-id"
              value={appointmentId}
              onChange={(event) =>
                setAppointmentId(event.target.value)
              }
              placeholder="Enter appointment ID"
              maxLength={100}
              autoComplete="off"
              required
              disabled={busy}
            />

            <label htmlFor="chat-management-token">
              Management token
            </label>

            <input
              id="chat-management-token"
              type="password"
              value={managementToken}
              onChange={(event) =>
                setManagementToken(event.target.value)
              }
              placeholder="Enter management token"
              maxLength={43}
              autoComplete="off"
              required
              disabled={busy}
            />

            <button
              type="submit"
              className="glow-chat-primary"
              disabled={busy || sessionExpired}
            >
              <ShieldCheck size={18} />

              Verify appointment
            </button>
          </form>
        )}

        {error && (
          <div className="glow-chat-error" role="alert">
            <AlertCircle size={19} />

            <span>{error}</span>
          </div>
        )}

        {notice && (
          <div className="glow-chat-notice" role="status">
            <CheckCircle2 size={19} />

            <span>{notice}</span>
          </div>
        )}

        {sessionExpired && (
          <div className="glow-chat-warning">
            Your chat session has expired.

            <Link to="/manage-booking">
              Manage your appointment
            </Link>
          </div>
        )}

        <div className="glow-chat-quick-actions">
          <button
            type="button"
            disabled={chatDisabled}
            onClick={() =>
              void sendMessage(
                "I want to book an appointment.",
              )
            }
          >
            <CalendarPlus size={16} />

            Book appointment
          </button>

          <button
            type="button"
            disabled={chatDisabled}
            onClick={openVerification}
          >
            <ShieldCheck size={16} />

            Verify appointment
          </button>

          <button
            type="button"
            disabled={chatDisabled}
            onClick={() => {
              if (!verificationActive) {
                openVerification();
                return;
              }

              void sendMessage(
                "I want to cancel my verified appointment.",
              );
            }}
          >
            <CalendarX size={16} />

            Cancel
          </button>

          <button
            type="button"
            disabled={chatDisabled}
            onClick={() => {
              if (!verificationActive) {
                openVerification();
                return;
              }

              void sendMessage(
                "I want to reschedule my verified appointment.",
              );
            }}
          >
            <CalendarClock size={16} />

            Reschedule
          </button>
        </div>

        <form
          className="glow-chat-input-form"
          onSubmit={handleSubmit}
        >
          <input
            type="text"
            aria-label="Chat message"
            placeholder={
              actionUnresolved || uncertain
                ? "Resolve the current action first..."
                : "Type your message..."
            }
            value={message}
            onChange={(event) =>
              setMessage(event.target.value)
            }
            maxLength={1000}
            disabled={chatDisabled}
          />

          <button
            type="submit"
            aria-label="Send message"
            disabled={
              chatDisabled || !message.trim()
            }
          >
            {busy ? (
              <LoaderCircle
                size={21}
                className="glow-chat-spinner"
              />
            ) : (
              <Send size={21} />
            )}
          </button>
        </form>

        <footer className="glow-chat-footer">
          English & Hinglish supported.
          Never share passwords or management tokens
          in the conversation.
        </footer>
      </section>
    </main>
  );
}