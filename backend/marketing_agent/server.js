/**
 * Production Express REST API Server for Aether AI Autonomous Marketing Agent.
 * Exposes endpoints for executing browser listings, submitting OTPs, and fetching task status.
 */

const express = require('express');
const cors = require('cors');
const PlaywrightMarketingWorker = require('./playwright_marketing_worker');

const app = express();
app.use(cors());
app.use(express.json());

const worker = new PlaywrightMarketingWorker({ headless: true });

// In-memory / cache store for live browser sessions
const activeTasks = new Map();

/**
 * Health check
 */
app.get('/health', (req, res) => {
  res.json({
    status: 'healthy',
    service: 'aether-marketing-agent-worker',
    engine: 'Playwright + Kimi K2.6',
    timestamp: new Date().toISOString()
  });
});

/**
 * Executes a directory listing or browser navigation step.
 */
app.post('/api/marketing/execute-step', async (req, res) => {
  try {
    const { taskId, userId, targetUrl, companyName, businessBio, websiteUrl, category } = req.body;
    if (!targetUrl || !companyName) {
      return res.status(400).json({ error: 'targetUrl and companyName are required' });
    }

    const result = await worker.executeListingWorkflow({
      userId: userId || 'anonymous_user',
      targetUrl,
      companyName,
      businessBio: businessBio || '',
      websiteUrl: websiteUrl || '',
      category: category || 'Technology'
    });

    if (taskId) {
      activeTasks.set(taskId, {
        taskId,
        userId,
        targetUrl,
        lastResult: result,
        updatedAt: Date.now()
      });
    }

    res.json(result);
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

/**
 * Human-in-the-Loop OTP / Verification Submission
 */
app.post('/api/marketing/submit-auth', async (req, res) => {
  try {
    const { taskId, userId, targetUrl, otpCode } = req.body;
    if (!targetUrl || !otpCode) {
      return res.status(400).json({ error: 'targetUrl and otpCode are required' });
    }

    const result = await worker.submitVerificationOtp({
      userId: userId || 'anonymous_user',
      targetUrl,
      otpCode
    });

    if (taskId && activeTasks.has(taskId)) {
      const prev = activeTasks.get(taskId);
      activeTasks.set(taskId, { ...prev, lastResult: result, updatedAt: Date.now() });
    }

    res.json(result);
  } catch (err) {
    res.status(500).json({ success: false, error: err.message });
  }
});

/**
 * Get current task status & live screenshot preview
 */
app.get('/api/marketing/task-status/:taskId', (req, res) => {
  const task = activeTasks.get(req.params.taskId);
  if (!task) {
    return res.status(404).json({ error: 'Task not found or expired' });
  }
  res.json(task);
});

const PORT = process.env.PORT || 3030;
app.listen(PORT, () => {
  console.log(`[Aether Marketing Agent] Server listening on port ${PORT}`);
});
