import { useEffect, useState } from "react";
import "./RedirectPage.scss";
import { handleCandidateAccess } from '@/common/utils/candidateAccess';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { useAuthActions } from '@/common/store/jotai/auth';

function RedirectPage() {
  const [status, setStatus] = useState("loading"); // loading, validating, success, error
  const [message, setMessage] = useState("Processing your request...");
  const [error, setError] = useState(null);
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const { candidateLogin } = useAuthActions();
  const apiUrl = `${import.meta.env.VITE_AUTH_API_BASE_URL}${import.meta.env.VITE_API_CANDIDATE_BASE}${import.meta.env.VITE_API_ENDPOINT_VALIDATE_NONCE}`;
  const handleCandidateClick = async (token) => {
    try {
      await handleCandidateAccess({
        searchParams,
        candidateLogin,
        navigate,
        token, // Pass token to handleCandidateAccess
      });
    } catch (error) {
      setError(error.message || 'Failed to access candidate dashboard.');
      setStatus("error");
      setMessage(error.message || 'Failed to access candidate dashboard.');
    }
  };
  
  useEffect(() => {
    const validateAndRedirect = async () => {
      try {
        // Get URL parameters
        const nonce = searchParams.get("nonce");
        const urlStatus = searchParams.get("status");

        if (!nonce) {
          const errorMsg = "Invalid request: Missing nonce parameter";
          setStatus("error");
          setMessage(errorMsg);
          setError(errorMsg);
          return;
        }

        // Check status (case-insensitive)
        if (urlStatus && urlStatus.toUpperCase() !== "SUCCESS") {
          const errorMsg = `Authentication failed: ${urlStatus || "Unknown error"}`;
          setStatus("error");
          setMessage(errorMsg);
          setError(errorMsg);
          return;
        }

        // Validate nonce
        setStatus("validating");
        setMessage("Validating your credentials...");

        let response;
        try {
          response = await fetch(apiUrl, {
            method: "POST",
            headers: {
              "Content-Type": "application/json",
              "Accept": "application/json",
            },
            body: JSON.stringify({ nonce }),
          });
        } catch (fetchError) {
          throw new Error("Failed to connect to server");
        }
        if (!response.ok) {
          const errorData = await response.json().catch(() => ({}));
          throw new Error(errorData.message || `Server error: ${response.status}`);
        }

        // Parse response to get token
        const data = await response.json();
        const token = data.token || data.data?.token;

        if (!token) {
          throw new Error("No token received from server");
        }

        // Success - redirect to portal
        setStatus("success");
        setMessage("Validation successful! Redirecting...");
        setError(null);
        await handleCandidateClick(token);
        
      } catch (error) {
        // Check if it's a CORS error
        if (error.message.includes("Failed to fetch") || error.name === "TypeError") {
          const errorMsg = "Connection error: Unable to reach the server. Please check if the backend is running and CORS is configured correctly.";
          setStatus("error");
          setMessage(errorMsg);
          setError(errorMsg);
        } else {
          const errorMsg = error.message || "An error occurred during validation. Please try again.";
          setStatus("error");
          setMessage(errorMsg);
          setError(errorMsg);
        }
      }
    };

    // Add a small delay to ensure DOM is ready
    const timer = setTimeout(() => {
      validateAndRedirect();
    }, 10);

    return () => clearTimeout(timer);
  }, []);

  return (
    <div className="redirect-page">
      <div className="redirect-container">
        <div className="redirect-content">
          {status === "loading" && (
            <>
              <div className="spinner"></div>
              <h2>Loading...</h2>
              <p>{message}</p>
            </>
          )}

          {status === "validating" && (
            <>
              <div className="spinner"></div>
              <h2>Validating</h2>
              <p>{message}</p>
            </>
          )}

          {status === "success" && (
            <>
              <div className="success-icon">✓</div>
              <h2>Success!</h2>
              <p>{message}</p>
            </>
          )}

          {status === "error" && (
            <>
              <div className="error-icon">✕</div>
              <h2>Error</h2>
              <p>{message}</p>
              {error && <p className="error-details">{error}</p>}
              <button
                className="retry-button"
                onClick={() => window.location.reload()}
              >
                Try Again
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

export default RedirectPage;