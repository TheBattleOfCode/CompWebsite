import js from '@eslint/js';
import importPlugin from 'eslint-plugin-import';
import jsxA11y from 'eslint-plugin-jsx-a11y';
import reactPlugin from 'eslint-plugin-react';
import reactHooksPlugin from 'eslint-plugin-react-hooks';
import reactRefreshPlugin from 'eslint-plugin-react-refresh';
import globals from 'globals';

export default [
	{
		ignores: ['node_modules/**', 'build/**', 'dist/**', 'coverage/**'],
	},
	js.configs.recommended,
	{
		files: ['**/*.{js,jsx}'],
		languageOptions: {
			ecmaVersion: 'latest',
			sourceType: 'module',
			globals: { ...globals.browser },
			parserOptions: { ecmaFeatures: { jsx: true } },
		},
		plugins: {
			react: reactPlugin,
			'react-hooks': reactHooksPlugin,
			import: importPlugin,
			'jsx-a11y': jsxA11y,
			'react-refresh': reactRefreshPlugin,
		},
		settings: {
			react: { version: 'detect' },
			'import/resolver': { node: { extensions: ['.js', '.jsx'] } },
		},
		rules: {
			...reactPlugin.configs.recommended.rules,
			...jsxA11y.configs.recommended.rules,
			'react/react-in-jsx-scope': 'off',
			'react/jsx-uses-react': 'off',
			'react/prop-types': 'off',
			'react-hooks/rules-of-hooks': 'error',
			'react-hooks/exhaustive-deps': 'warn',
			'react-refresh/only-export-components': ['warn', { allowConstantExport: true }],
			'import/order': [
				'error',
				{
					groups: ['builtin', 'external', 'internal', 'parent', 'sibling', 'index'],
					'newlines-between': 'always',
					alphabetize: { order: 'asc', caseInsensitive: true },
				},
			],
			'no-unused-vars': ['error', { argsIgnorePattern: '^_', varsIgnorePattern: '^_' }],
			'no-console': ['warn', { allow: ['warn', 'error'] }],
		},
	},
	{
		files: ['*.config.js'],
		languageOptions: { globals: { ...globals.node } },
	},
	{
		files: ['src/**/*.test.{js,jsx}', 'src/setupTests.js', 'src/test/**/*.{js,jsx}'],
		languageOptions: { globals: { ...globals.node, ...globals.vitest } },
		rules: { 'react-refresh/only-export-components': 'off' },
	},
];
