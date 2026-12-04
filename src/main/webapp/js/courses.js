const button = document.getElementById('refresh-button');
const logoutButton = document.getElementById('logout-button');
const panel = document.getElementById('course-panel');
const message = document.getElementById('courses-message');
const list = document.getElementById('course-list');
const count = document.getElementById('course-count');
const empty = document.getElementById('empty-message');

function renderCourses(courses) {
  const rows = courses.map(course => {
    const row = document.createElement('tr');
    const values = [course.courseId, course.courseName, course.teacherName,
      course.credits, course.capacity, course.remaining];
    for (const value of values) {
      const cell = document.createElement('td');
      cell.textContent = String(value);
      row.append(cell);
    }
    return row;
  });
  list.replaceChildren(...rows);
  count.textContent = `${courses.length} 门课程`;
  empty.hidden = courses.length !== 0;
}

async function loadCourses() {
  if (button.disabled) return;
  button.disabled = true;
  panel.setAttribute('aria-busy', 'true');
  message.classList.remove('error');
  message.textContent = '正在读取课程…';
  empty.hidden = true;
  list.replaceChildren();
  count.textContent = '正在查询';
  try {
    const response = await fetch('./api/courses', {
      credentials: 'same-origin',
      cache: 'no-store'
    });
    let result;
    try {
      result = await response.json();
    } catch {
      throw new Error('服务器返回了无法读取的结果，请稍后重试。');
    }
    if (!result || typeof result !== 'object') {
      throw new Error('服务器返回的结果格式不正确，请稍后重试。');
    }
    if (response.status === 401 && result.code === 'UNAUTHORIZED') {
      message.textContent = '请先登录，正在返回登录页…';
      location.replace('./index.html?reason=login');
      return;
    }
    if (response.status !== 200 || result.code !== 'SUCCESS' || !Array.isArray(result.data)) {
      throw new Error('暂时无法读取课程，请稍后重试。');
    }
    renderCourses(result.data);
    message.textContent = result.data.length === 0 ? '暂无可选课程。' : '已读取最新课程。';
  } catch (error) {
    count.textContent = '读取失败';
    message.textContent = error instanceof TypeError
      ? '无法连接服务器，请确认 Tomcat 已启动，再刷新课程。'
      : error.message;
    message.classList.add('error');
  } finally {
    panel.setAttribute('aria-busy', 'false');
    button.disabled = false;
  }
}

button.addEventListener('click', loadCourses);

logoutButton.addEventListener('click', async () => {
  if (logoutButton.disabled) return;
  logoutButton.disabled = true;
  message.classList.remove('error');
  message.textContent = '正在退出登录…';

  try {
    const response = await fetch('./api/logout', {
      method: 'POST',
      credentials: 'same-origin',
      cache: 'no-store'
    });
    const result = await response.json();
    if (response.status !== 200 || result.code !== 'SUCCESS') {
      throw new Error('退出失败，请重试。');
    }
    location.replace('./index.html');
  } catch (error) {
    message.classList.add('error');
    message.textContent = error instanceof TypeError
      ? '无法连接服务器，请确认 Tomcat 已启动，再试一次。'
      : '退出失败，请重试。';
    logoutButton.disabled = false;
  }
});

loadCourses();
