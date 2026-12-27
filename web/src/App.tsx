import { useEffect, useState } from "react";

interface HealthResponse {
  status: "UP" | "DOWN";
}

type ConnectionStatus =
  | "CHECKING"
  | "UP"
  | "DOWN"
  | "ERROR";

function App() {

  const [status, setStatus] =
    useState<ConnectionStatus>("CHECKING");

  const [lastChecked, setLastChecked] =
    useState<string>("Not checked yet");

  async function checkHealth(signal?: AbortSignal) {

    setStatus("CHECKING");

    try {

      const response = await fetch("/health", {
        signal,
        cache: "no-store"
      });

      if (response.status !== 200 &&
          response.status !== 503) {

        throw new Error("Unexpected server response");
      }

      const data: HealthResponse =
        await response.json();

      if (response.ok && data.status === "UP") {

        setStatus("UP");

      } else if (
        response.status === 503 &&
        data.status === "DOWN"
      ) {

        setStatus("DOWN");

      } else {

        throw new Error("Invalid health response");

      }

    } catch {

      if (signal?.aborted) {
        return;
      }

      setStatus("ERROR");

    } finally {

      if (!signal?.aborted) {

        setLastChecked(
          new Date().toLocaleTimeString()
        );
      }
    }
  }

  useEffect(() => {

    const controller = new AbortController();

    void checkHealth(controller.signal);

    return () => controller.abort();

  }, []);

  const backendStatus =
    status === "CHECKING"
      ? "Checking..."
      : status === "ERROR"
        ? "Unavailable"
        : "Connected";

  const databaseStatus =
    status === "UP"
      ? "Connected"
      : status === "DOWN"
        ? "Disconnected"
        : status === "ERROR"
          ? "Unknown"
          : "Checking...";

  return (

    <div className="app">

      <header className="header">

        <div className="brand">
          <div className="logo">TS</div>
          <h2>TenantSplice</h2>
        </div>

        <span className="environment">
          Local Development
        </span>

      </header>

      <main className="container">

        <p className="eyebrow">
          SYSTEM OVERVIEW
        </p>

        <h1>Recovery Console</h1>

        <p className="description">
          Monitor backend availability and
          PostgreSQL connectivity.
        </p>

        <section className="cards">

          <article className="card">

            <h3>Backend API</h3>

            <p className="technology">
              Spring Boot
            </p>

            <div className="status">

              <span
                className={
                  "dot " +
                  (status === "ERROR"
                    ? "red"
                    : status === "CHECKING"
                      ? "yellow"
                      : "green")
                }
              />

              {backendStatus}

            </div>

            <p className="port">
              Port 8081
            </p>

          </article>

          <article className="card">

            <h3>Database</h3>

            <p className="technology">
              PostgreSQL
            </p>

            <div className="status">

              <span
                className={
                  "dot " +
                  (status === "UP"
                    ? "green"
                    : status === "DOWN"
                      ? "red"
                      : "yellow")
                }
              />

              {databaseStatus}

            </div>

            <p className="port">
              Port 5432
            </p>

          </article>

        </section>

        <section className="action-bar">

          <p>
            Last checked: {lastChecked}
          </p>

          <button
            onClick={() => void checkHealth()}
            disabled={status === "CHECKING"}
          >
            {status === "CHECKING"
              ? "Checking..."
              : "Refresh Connection"}
          </button>

        </section>

        <div aria-live="polite">

          {status === "UP" && (
            <div className="message success">
              Backend and database are connected.
            </div>
          )}

          {status === "DOWN" && (
            <div className="message error">
              Backend is running, but the database
              health check failed.
            </div>
          )}

          {status === "ERROR" && (
            <div className="message error">
              Unable to reach the backend.
              Check your Spring Boot server.
            </div>
          )}

        </div>

      </main>

    </div>
  );
}

export default App;