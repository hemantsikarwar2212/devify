import os
import asyncio
import httpx
from google.antigravity import Agent, LocalAgentConfig

# The OpenRouter API Endpoint
OPENROUTER_API_URL = "https://openrouter.ai/api/v1/chat/completions"


# Define the OpenRouter Router tool
# List of free models in priority order.
# If a model fails due to rate limits (HTTP 429), timeouts, or server errors,
# the code will dynamically fall back to the next model in the list.
FALLBACK_MODELS = [
    "openai/gpt-oss-120b:free",
    "openai/gpt-oss-20b:free",
    "nvidia/nemotron-3-super-120b-a12b:free",
    "nvidia/nemotron-3-nano-30b-a3b:free",
    "nvidia/nemotron-nano-9b-v2:free",
    "openrouter/free"  # Final catch-all free models router
]


# Define the OpenRouter Router tool
async def call_openrouter_router(user_prompt: str) -> str:
    """
    Forwards a user prompt to OpenRouter's API, attempting a prioritized list of
    free models. If a model encounters a rate limit, timeout, or server error,
    it automatically falls back to the next model in the list.

    Args:
        user_prompt: The raw prompt or instruction text to send to the router.

    Returns:
        The response content string from the first successful model, or a descriptive error message.
    """
    # 1. Securely fetch API Key from the environment
    api_key = os.getenv("OPENROUTER_API_KEY")
    if not api_key:
        return (
            "Error: The OPENROUTER_API_KEY environment variable is not set. "
            "Please configure the key to authenticate with OpenRouter."
        )

    headers = {
        "Authorization": f"Bearer {api_key}",
        "Content-Type": "application/json",
        # Optional metadata to show up in OpenRouter logs/rankings
        "HTTP-Referer": "https://github.com/google-antigravity/antigravity-sdk-python",
        "X-Title": "Antigravity OpenRouter Agent"
    }

    # Iterate through the prioritized models list
    for i, model in enumerate(FALLBACK_MODELS):
        print(f"\n[{i+1}/{len(FALLBACK_MODELS)}] Attempting to call model: {model}...")
        
        payload = {
            "model": model,
            "messages": [
                {"role": "user", "content": user_prompt}
            ]
        }

        # Perform network call with robust timeout and connection management
        try:
            async with httpx.AsyncClient() as client:
                response = await client.post(
                    OPENROUTER_API_URL,
                    headers=headers,
                    json=payload,
                    timeout=20.0  # Slightly shorter timeout per model to allow quick fallbacks
                )
                
                # Check for rate limits or server errors returned as JSON error objects
                data = response.json()
                if "error" in data:
                    error_msg = data["error"].get("message", "Unknown API error.")
                    error_code = data["error"].get("code", 500)
                    print(f"  -> Model {model} returned API error: {error_msg} (Code: {error_code})")
                    if i < len(FALLBACK_MODELS) - 1:
                        print("  -> Attempting next fallback model...")
                        continue
                    else:
                        return f"Error: All fallback models failed. Last error: {error_msg}"

                response.raise_for_status()
                
                # Parse the output JSON payload safely
                choices = data.get("choices", [])
                if choices:
                    content = choices[0].get("message", {}).get("content", "").strip()
                    print(f"  -> Success! Handled by: {model}")
                    return content
                else:
                    print(f"  -> Model {model} returned empty choices. Retrying next model...")
                    continue

        except (httpx.ConnectTimeout, httpx.ReadTimeout) as e:
            print(f"  -> Model {model} timed out: {type(e).__name__}")
            if i < len(FALLBACK_MODELS) - 1:
                print("  -> Attempting next fallback model...")
                continue
            return f"Error: All fallback models failed. Last error: Connection/Read timeout on {model}"
            
        except httpx.HTTPStatusError as e:
            status_code = e.response.status_code
            print(f"  -> Model {model} returned HTTP Status Code: {status_code}")
            if i < len(FALLBACK_MODELS) - 1:
                print("  -> Attempting next fallback model...")
                continue
            return f"Error: All fallback models failed. Last error: HTTP {status_code} - {e.response.text}"
            
        except Exception as e:
            print(f"  -> Model {model} encountered unexpected error: {str(e)}")
            if i < len(FALLBACK_MODELS) - 1:
                print("  -> Attempting next fallback model...")
                continue
            return f"Error: All fallback models failed. Last error: {str(e)}"
            
    return "Error: Unknown execution state. Fallback loop completed without success."



# Subclass the Agent class to expose the start_conversation() method requested by specifications
class CustomAgent(Agent):
    """
    Custom Agent class wrapping the google-antigravity Agent.
    Implements start_conversation() to expose the underlying conversation object.
    """
    def start_conversation(self):
        """
        Starts or returns the active stateful Conversation session associated with this Agent.
        """
        if not hasattr(self, "conversation") or self.conversation is None:
            raise RuntimeError(
                "Agent session has not been initialized. "
                "Ensure you run 'async with CustomAgent(...) as agent:' before starting a conversation."
            )
        return self.conversation


# Interactive terminal conversational loop
async def main():
    # Print welcome instructions
    print("=" * 70)
    print("Google Antigravity SDK - OpenRouter Auto Router Integration")
    print("=" * 70)

    # Validate environment variables up front
    if not os.getenv("OPENROUTER_API_KEY"):
        print("WARNING: 'OPENROUTER_API_KEY' is not set in the environment.")
        print("Please configure it before sending messages that use the OpenRouter tool.")
        print("  Windows PowerShell:  $env:OPENROUTER_API_KEY='your-key-here'")
        print("  Windows CMD:         set OPENROUTER_API_KEY=your-key-here")
        print("  macOS/Linux:        export OPENROUTER_API_KEY='your-key-here'\n")

    if not os.getenv("GEMINI_API_KEY"):
        print("WARNING: 'GEMINI_API_KEY' is not set in the environment.")
        print("The Antigravity SDK agent requires a Gemini API key to run its core planner/orchestrator.")
        print("Please set your Gemini API key:")
        print("  Windows PowerShell:  $env:GEMINI_API_KEY='your-gemini-key'")
        print("  Windows CMD:         set GEMINI_API_KEY=your-gemini-key")
        print("  macOS/Linux:        export GEMINI_API_KEY='your-gemini-key'\n")

    # 1. Configure the Agent with our custom OpenRouter tool
    config = LocalAgentConfig(
        tools=[call_openrouter_router]
    )

    # 2. Start the Agent session
    try:
        async with CustomAgent(config) as agent:
            # 3. Retrieve the Conversation object using start_conversation()
            conversation = agent.start_conversation()
            
            print("Conversation started. Type your message below (type 'exit' or 'quit' to stop).")
            print("-" * 70)

            # 4. Standard terminal-based conversational loop
            while True:
                try:
                    user_input = input("\nYou: ").strip()
                    if not user_input:
                        continue
                    
                    if user_input.lower() in ["exit", "quit"]:
                        print("\nEnding session. Goodbye!")
                        break

                    print("Agent is processing...")
                    
                    # 5. Send prompt to the conversation session
                    response_text = await call_openrouter_router(user_input)
                    
                    print(f"\nAgent: {response_text}")

                except (KeyboardInterrupt, EOFError):
                    print("\nSession interrupted. Exiting...")
                    break
                except Exception as loop_err:
                    print(f"\nError processing turn: {loop_err}")

    except Exception as init_err:
        print(f"Failed to initialize Agent Session: {init_err}")


if __name__ == "__main__":
    asyncio.run(main())
