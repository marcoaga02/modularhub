document.addEventListener('DOMContentLoaded', () => {
  const select = document.getElementById('login-select-toggle');
  if (!select) {
    return;
  }

  const dropdown = document.createElement('details');
  dropdown.className = 'select';

  const toggle = document.createElement('summary');
  toggle.className = 'select-toggle';
  toggle.setAttribute(
    'aria-label',
    `${select.getAttribute('aria-label')}: ${select.selectedOptions[0].text}`,
  );
  toggle.append(icon('globe'), select.selectedOptions[0].text, icon('chevron-down'));

  const list = document.createElement('ul');
  list.className = 'select-list';
  list.append(...Array.from(select.options, languageItem));

  dropdown.append(toggle, list);
  select.parentElement.replaceWith(dropdown);

  document.addEventListener('click', (event) => {
    if (!dropdown.contains(event.target)) {
      dropdown.open = false;
    }
  });
  dropdown.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      dropdown.open = false;
      toggle.focus();
    }
  });

  function icon(name) {
    const element = document.createElement('i');
    element.className = `pi pi-${name}`;
    element.setAttribute('aria-hidden', 'true');
    return element;
  }

  function languageItem(option) {
    const link = document.createElement('a');
    link.href = option.value;
    link.textContent = option.text;
    link.className = 'select-option';
    if (option.selected) {
      link.setAttribute('aria-current', 'true');
    }

    const item = document.createElement('li');
    item.append(link);
    return item;
  }
});
