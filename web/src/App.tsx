import { useEffect, useState } from "react";
import TenantList from "./components/TenantList";


// Define the expected health API response
interface HealthResponse {
  status: "UP" | "DOWN";
}


// Possible connection states
type ConnectionStatus =
  | "CHECKING"
  | "UP"
  | "DOWN"
  | "ERROR";


function App() {

  // Store current connection status
  const [status, setStatus] =
    useState<ConnectionStatus>("CHECKING");

  // Store last connection check time
  const [lastChecked, setLastChecked] =
    useState<string>("Not checked yet");


  // Check backend and database connectivity
  async function checkHealth(signal?: AbortSignal) {

    setStatus("CHECKING");

    try {

      const response = await fetch("/health", {
        signal,
        cache: "no-store"
      });

      if (
        response.status !== 200 &&
        response.status !== 503
      ) {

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


  // Automatically check connection on page load
  useEffect(() => {

    const controller = new AbortController();

    void checkHealth(controller.signal);

    return () => controller.abort();

  }, []);


  // Determine backend status
  const backendStatus =
    status === "CHECKING"
      ? "Checking..."
      : status === "ERROR"
        ? "Unavailable"
        : "Connected";


  // Determine database status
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

      {/* Application Header */}

      <header className="header">

        <div className="brand">

          <div className="logo">
            TS
          </div>

          <h2>TenantSplice</h2>

        </div>

        <span className="environment">
          Local Development
        </span>

      </header>


      {/* Main Dashboard */}

      <main className="container">

        <p className="eyebrow">
          SYSTEM OVERVIEW
        </p>

        <h1>Recovery Console</h1>

        <p className="description">
          Monitor backend availability and
          PostgreSQL connectivity.
        </p>


        {/* Connection Status Cards */}

        <section className="cards">

          {/* Backend API Card */}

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


          {/* PostgreSQL Database Card */}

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


        {/* Refresh Connection Section */}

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


        {/* Connection Status Messages */}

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


        {/* Registered Tenants Section */}

        <TenantList />


      </main>

    </div>
  );
}

export default App;