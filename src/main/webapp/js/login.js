const form = document.getElementById('login-form');
const button = document.getElementById('login-button');
const message = document.getElementById('login-message');
const passwordInput = document.getElementById('password');

if (new URLSearchParams(location.search).get('reason') === 'login') {
  message.textContent = '请先登录，或重新登录后查看课程。';
  message.classList.add('error');
}

form.addEventListener('submit', async event => {
  event.preventDefault();
  if (button.disabled) return;

  const studentId = document.getElementById('student-id').value;
  const password = passwordInput.value;
  message.classList.remove('error');
  button.disabled = true;
  button.textContent = '正在登录…';
  message.textContent = '正在验证登录信息…';
  try {
    // 原样发送输入内容，空格和大小写均由服务器按账号规则处理。
    const response = await fetch('./api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8' },
      body: new URLSearchParams({ studentId, password }),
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
    if (response.status === 200 && result.code === 'SUCCESS') {
      message.textContent = '登录成功，正在打开课程页面…';
      location.replace('./courses.html');
      return;
    }
    if (response.status === 400 && result.code === 'INVALID_PARAMETER') {
      message.textContent = result.message || '学号和密码参数无效。';
    } else if (response.status === 401 && result.code === 'INVALID_CREDENTIALS') {
      message.textContent = result.message || '学号或密码错误。';
    } else {
      message.textContent = '服务器暂时无法完成登录，请稍后重试。';
    }
    message.classList.add('error');
  } catch (error) {
    message.textContent = error instanceof TypeError
      ? '无法连接服务器，请确认 Tomcat 已启动。'
      : error.message;
    message.classList.add('error');
  } finally {
    passwordInput.value = '';
    button.disabled = false;
    button.textContent = '登录';
  }
});
