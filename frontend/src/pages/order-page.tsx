import { useEffect, useMemo, useRef, useState } from "react";

type Project = { id: number; name: string; group: "toxin" | "heavyMetal" };
type Cup = { qrCode: string; weight: number };
type DeviceStatus = { value: number; updatedAt: string } | null;
type DeviceError = { code: string; message: string; updatedAt: string } | null;
type CurrentTask = {
  taskId: string;
  orderNumber: string;
  sampleType: number;
  projects: number[];
  confirmed: boolean;
  receivedAt: string;
  cups: Cup[];
  status: DeviceStatus;
  error: DeviceError;
  lastData: string | null;
};

const projects: Project[] = [
  { id: 1, name: "黄曲霉毒素", group: "toxin" },
  { id: 5, name: "玉米赤霉烯酮毒素", group: "toxin" },
  { id: 9, name: "呕吐毒素", group: "toxin" },
  { id: 43, name: "重金属铅", group: "heavyMetal" },
  { id: 44, name: "重金属镉", group: "heavyMetal" },
];
const defaultProjects: Record<number, number[]> = { 1: [1, 5, 9], 2: [5, 9] };

function getLocalDateKey(date = new Date()): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function getDailyPreferenceKey(): string {
  return `grinder-projects-${getLocalDateKey()}`;
}

function getClearedTaskKey(): string {
  return `grinder-cleared-task-${getLocalDateKey()}`;
}

async function requestJson<ResponseData>(
  path: string,
  method = "GET",
  requestBody?: unknown,
): Promise<ResponseData> {
  const apiBase = import.meta.env.DEV ? "" : "http://127.0.0.1:8080";
  const response = await fetch(`${apiBase}${path}`, {
    method,
    headers: { "Content-Type": "application/json" },
    body: requestBody === undefined ? undefined : JSON.stringify(requestBody),
  });
  const responseText = await response.text();
  if (!responseText.trim())
    throw new Error(`后端返回空响应（HTTP ${response.status}）`);
  const responseBody = JSON.parse(responseText) as {
    code: number;
    message: string;
    data: ResponseData;
  };
  if (!response.ok || responseBody.code !== 0)
    throw new Error(
      responseBody.message || `请求失败（HTTP ${response.status}）`,
    );
  return responseBody.data;
}

function readProjectPreferences(): Record<string, number[]> {
  try {
    const storedPreferences: unknown = JSON.parse(
      localStorage.getItem(getDailyPreferenceKey()) || "{}",
    );
    if (!storedPreferences || typeof storedPreferences !== "object") return {};
    const validatedPreferences: Record<string, number[]> = {};
    for (const [sampleKey, projectValue] of Object.entries(storedPreferences)) {
      if (Array.isArray(projectValue)) {
        validatedPreferences[sampleKey] = projectValue.filter(
          (projectId): projectId is number =>
            typeof projectId === "number" && Number.isInteger(projectId),
        );
      }
    }
    return validatedPreferences;
  } catch {
    return {};
  }
}

function getDefaultProjects(sampleType: number): number[] {
  return [...(defaultProjects[sampleType] || defaultProjects[1])];
}

export function OrderPage() {
  const [taskNumber, setTaskNumber] = useState("");
  const [sampleType, setSampleType] = useState(1);
  const [selectedProjectIds, setSelectedProjectIds] = useState<number[]>(
    defaultProjects[1],
  );
  const [currentTask, setCurrentTask] = useState<CurrentTask | null>(null);
  const [dialog, setDialog] = useState<{
    title: string;
    message: string;
    success: boolean;
  } | null>(null);
  const [saving, setSaving] = useState(false);
  const editingOrder = useRef(false);
  const synchronizedTaskId = useRef<string | null>(null);
  const clearedTaskId = useRef<string | null>(null);

  const sampleName = sampleType === 1 ? "玉米" : "小麦";
  const statusName = useMemo(() => {
    const statusValue = currentTask?.status?.value;
    return statusValue === undefined
      ? "尚无状态上报"
      : ["空闲", "运行中", "完成", "故障"][statusValue] || "未知";
  }, [currentTask]);

  const loadCurrentTask = async () => {
    const receivedTask = await requestJson<CurrentTask | null>(
      "/gateway/tasks/current",
    );
    const normalizedTask = receivedTask
      ? {
          ...receivedTask,
          orderNumber: String(receivedTask.orderNumber ?? ""),
          projects: Array.isArray(receivedTask.projects)
            ? receivedTask.projects
            : [],
          cups: Array.isArray(receivedTask.cups) ? receivedTask.cups : [],
        }
      : null;
    setCurrentTask(normalizedTask);
    if (normalizedTask) {
      const persistedClearedTaskId = localStorage.getItem(getClearedTaskKey());
      if (persistedClearedTaskId) {
        clearedTaskId.current = persistedClearedTaskId;
      }
      const taskChanged = synchronizedTaskId.current !== normalizedTask.taskId;
      if (!editingOrder.current || taskChanged) {
        const currentSampleType = Number(normalizedTask.sampleType);
        const taskReceivedDate = new Date(normalizedTask.receivedAt);
        const taskReceivedToday =
          !Number.isNaN(taskReceivedDate.getTime()) &&
          getLocalDateKey(taskReceivedDate) === getLocalDateKey();
        const dailyPreferences = readProjectPreferences();
        const savedProjects = dailyPreferences[String(currentSampleType)];
        const projectsForForm = Array.isArray(savedProjects)
          ? savedProjects
          : taskReceivedToday && Array.isArray(normalizedTask.projects)
            ? normalizedTask.projects
            : getDefaultProjects(currentSampleType);
        if (clearedTaskId.current !== normalizedTask.taskId) {
          setTaskNumber(String(normalizedTask.orderNumber ?? ""));
        }
        setSampleType(currentSampleType);
        setSelectedProjectIds(projectsForForm);
        editingOrder.current = false;
      }
      synchronizedTaskId.current = normalizedTask.taskId;
    } else {
      synchronizedTaskId.current = null;
    }
  };

  useEffect(() => {
    let pageActive = true;
    const refreshTask = () =>
      loadCurrentTask().catch((error: Error) => {
        if (pageActive)
          setDialog({
            title: "连接失败",
            message: error.message,
            success: false,
          });
      });
    refreshTask();
    const refreshTimer = window.setInterval(refreshTask, 2000);
    return () => {
      pageActive = false;
      window.clearInterval(refreshTimer);
    };
  }, []);

  const changeSampleType = (nextSampleType: number) => {
    editingOrder.current = true;
    setSampleType(nextSampleType);
    const preferences = readProjectPreferences();
    setSelectedProjectIds(
      preferences[String(nextSampleType)] || getDefaultProjects(nextSampleType),
    );
  };

  const toggleProject = (projectId: number) => {
    editingOrder.current = true;
    setSelectedProjectIds((currentProjectIds) =>
      currentProjectIds.includes(projectId)
        ? currentProjectIds.filter((selectedId) => selectedId !== projectId)
        : [...currentProjectIds, projectId].sort(
            (leftId, rightId) => leftId - rightId,
          ),
    );
  };

  const saveOrder = async () => {
    editingOrder.current = true;
    const enteredTaskNumber = String(taskNumber ?? "").trim();
    if (!enteredTaskNumber) {
      setDialog({
        title: "无法保存",
        message: "请输入检测单号。上位机订单需要先提交后才能自动填入单号。",
        success: false,
      });
      return;
    }
    if (!selectedProjectIds.length) {
      setDialog({
        title: "无法保存",
        message: "至少选择一个检测项目。",
        success: false,
      });
      return;
    }
    const requestSampleType = Number.isInteger(Number(sampleType))
      ? Number(sampleType)
      : 1;
    if (requestSampleType !== 1 && requestSampleType !== 2) {
      setDialog({
        title: "无法保存",
        message: "样本类型必须是数字 1 或 2。",
        success: false,
      });
      return;
    }
    setSaving(true);
    try {
      const createdTask = await requestJson<{ taskId: string }>(
        "/api/order",
        "POST",
        {
          orderNumber: enteredTaskNumber,
          sampleType: requestSampleType,
          source: "manual",
        },
      );
      await requestJson("/gateway/tasks/current/projects", "PUT", {
        projects: selectedProjectIds,
      });
      await requestJson("/gateway/tasks/current/confirm", "POST", {});
      const preferences = readProjectPreferences();
      preferences[String(requestSampleType)] = selectedProjectIds;
      localStorage.setItem(
        getDailyPreferenceKey(),
        JSON.stringify(preferences),
      );
      editingOrder.current = false;
      clearedTaskId.current = createdTask.taskId;
      localStorage.setItem(getClearedTaskKey(), createdTask.taskId);
      setTaskNumber("");
      await loadCurrentTask();
      setDialog({
        title: "保存成功",
        message: "订单、项目和编码已保存，粉碎机可以读取当前杯数据。",
        success: true,
      });
    } catch (error) {
      setDialog({
        title: "保存失败",
        message: error instanceof Error ? error.message : "保存订单失败。",
        success: false,
      });
    } finally {
      setSaving(false);
    }
  };

  const resetCurrentTask = async () => {
    await requestJson("/gateway/tasks/current/reset", "POST", {});
    editingOrder.current = false;
    synchronizedTaskId.current = null;
    clearedTaskId.current = null;
    setCurrentTask(null);
    setTaskNumber("");
    setSelectedProjectIds(getDefaultProjects(sampleType));
    setDialog({ title: "已重置", message: "当前任务已清空。", success: true });
  };

  return (
    <>
      <header className="top-bar">
        <h1>粉碎系统参数设置</h1>
      </header>
      <main className="page-grid">
        <section className="card order-card">
          <div className="section-heading">
            <div>
              <h2>检测配置</h2>
            </div>
            <span className="status-pill">
              {currentTask?.confirmed ? "已确认" : "待确认"}
            </span>
          </div>
          <div className="order-fields">
            <label className="field field-wide">
              检测单号
              <input
                value={taskNumber}
                maxLength={64}
                onChange={(event) => {
                  editingOrder.current = true;
                  setTaskNumber(event.target.value);
                }}
                placeholder="请输入检测单号"
              />
            </label>
            <label className="field">
              样本类型
              <select
                value={sampleType}
                onChange={(event) =>
                  changeSampleType(Number(event.target.value))
                }
              >
                <option value={1}>玉米</option>
                <option value={2}>小麦</option>
              </select>
            </label>
          </div>
          <div className="project-heading">
            <div>
              <h3>检测项目</h3>
              <p>选择 {sampleName} 后自动载入默认项目，可按本单调整。</p>
            </div>
            <span>{selectedProjectIds.length} 项已选</span>
          </div>
          <div className="project-grid">
            {projects.map((project) => (
              <label
                className={`project-option ${selectedProjectIds.includes(project.id) ? "selected" : ""}`}
                key={project.id}
              >
                <input
                  type="checkbox"
                  checked={selectedProjectIds.includes(project.id)}
                  onChange={() => toggleProject(project.id)}
                />
                <span>{project.name}</span>
              </label>
            ))}
          </div>
          <button
            className="primary-button save-button"
            disabled={saving || !String(taskNumber ?? "").trim()}
            onClick={saveOrder}
          >
            {saving ? "确定中…" : "下一步"}
          </button>
          <p className="form-hint">
            选择项目后点击下一步，才会生成编码并允许粉碎机取数。
          </p>
        </section>

        <section className="card task-card">
          <div className="section-heading">
            <div>
              <h2>当前粉碎任务</h2>
            </div>
            <button className="text-button" onClick={resetCurrentTask}>
              重置
            </button>
          </div>
          {currentTask ? (
            <div className="task-details">
              <div>
                <span>单号</span>
                <b>{currentTask.orderNumber}</b>
              </div>
              <div>
                <span>任务 ID</span>
                <b>{currentTask.taskId}</b>
              </div>
              <div>
                <span>样本</span>
                <b>{currentTask.sampleType === 1 ? "玉米" : "小麦"}</b>
              </div>
              <div>
                <span>设备状态</span>
                <b>{statusName}</b>
              </div>
              <div>
                <span>最近取数</span>
                <b>{currentTask.lastData || "尚未取数"}</b>
              </div>
            </div>
          ) : (
            <p className="empty-state">暂无活动任务</p>
          )}
        </section>

        <section className="card preview-card">
          <div className="section-heading">
            <div>
              <span className="eyebrow">CUP PREVIEW</span>
              <h2>杯数据与编码</h2>
            </div>
            <span className="status-pill">
              {currentTask?.cups?.length || 0} 杯
            </span>
          </div>
          {currentTask?.cups?.length ? (
            currentTask.cups.map((cup, cupIndex) => (
              <article className="cup-card" key={`${cup.qrCode}-${cupIndex}`}>
                <div className="cup-title">
                  <b>{cup.weight === 20 ? "毒素杯" : "重金属杯"}</b>
                  <span>{cup.weight} g</span>
                </div>
                <code>{cup.qrCode}</code>
              </article>
            ))
          ) : (
            <p className="empty-state">确认订单后显示编码预览。</p>
          )}
        </section>
      </main>
      {dialog && (
        <div className="dialog-backdrop" onClick={() => setDialog(null)}>
          <div
            className={`dialog ${dialog.success ? "dialog-success" : ""}`}
            onClick={(event) => event.stopPropagation()}
          >
            <div className="dialog-mark">{dialog.success ? "✓" : "!"}</div>
            <h2>{dialog.title}</h2>
            <p>{dialog.message}</p>
            <button className="primary-button" onClick={() => setDialog(null)}>
              知道了
            </button>
          </div>
        </div>
      )}
    </>
  );
}
